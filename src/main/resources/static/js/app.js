/*
 * Archive — Painel Web Demo (HTML + CSS + JS puro, sem build).
 * Consome a própria API: /auth/*, /api/categorias, /api/documentos.
 */
(function () {
    'use strict';

    const TOKEN_KEY = 'archive.token';
    const PAGE_SIZE = 10;

    const state = {
        categorias: [],
        page: 0,
        totalPages: 0,
        filtros: {},
        documentoAtual: null
    };

    const $ = (sel) => document.querySelector(sel);
    const $$ = (sel) => Array.from(document.querySelectorAll(sel));

    // ------------------------------------------------------------------
    // Token / sessão
    // ------------------------------------------------------------------
    function getToken() { return localStorage.getItem(TOKEN_KEY); }
    function setToken(t) { localStorage.setItem(TOKEN_KEY, t); }
    function clearToken() { localStorage.removeItem(TOKEN_KEY); }

    function decodeJwt(token) {
        try {
            const payload = token.split('.')[1].replace(/-/g, '+').replace(/_/g, '/');
            const json = decodeURIComponent(atob(payload).split('').map(
                (c) => '%' + ('00' + c.charCodeAt(0).toString(16)).slice(-2)).join(''));
            return JSON.parse(json);
        } catch (e) {
            return null;
        }
    }

    function tokenValido(token) {
        const payload = token && decodeJwt(token);
        return !!payload && (!payload.exp || payload.exp * 1000 > Date.now());
    }

    // ------------------------------------------------------------------
    // Cliente HTTP
    // ------------------------------------------------------------------
    class ApiError extends Error {
        constructor(status, message) { super(message); this.status = status; }
    }

    async function api(path, { method = 'GET', body, auth = true, form = false } = {}) {
        const headers = {};
        if (auth) {
            const token = getToken();
            if (token) headers['Authorization'] = 'Bearer ' + token;
        }
        let payload;
        if (body !== undefined) {
            if (form) {
                payload = body; // FormData: o navegador define o boundary do multipart
            } else {
                headers['Content-Type'] = 'application/json';
                payload = JSON.stringify(body);
            }
        }

        let res;
        try {
            res = await fetch(path, { method, headers, body: payload });
        } catch (e) {
            throw new ApiError(0, 'Não foi possível conectar à API.');
        }

        if (res.status === 401 && auth) {
            sessaoExpirada();
            throw new ApiError(401, 'Sessão expirada. Faça login novamente.');
        }

        if (res.status === 204) return null;

        const text = await res.text();
        let data = null;
        if (text) {
            try { data = JSON.parse(text); } catch (e) { data = text; }
        }

        if (!res.ok) {
            throw new ApiError(res.status, mensagemErro(res.status, data));
        }
        return data;
    }

    function mensagemErro(status, data) {
        if (data && typeof data === 'object') {
            let msg = data.message || data.error || ('Erro ' + status);
            if (Array.isArray(data.details) && data.details.length) {
                msg += '\n' + data.details.map((d) => '• ' + d).join('\n');
            }
            return msg;
        }
        if (status === 413) return 'Arquivo excede o limite máximo permitido de 25 MB';
        if (status === 403) return 'Acesso negado.';
        return 'Erro ' + status + (typeof data === 'string' && data && data.length < 200 ? ': ' + data : '');
    }

    // ------------------------------------------------------------------
    // UI helpers
    // ------------------------------------------------------------------
    let loadingCount = 0;
    function loading(on, texto) {
        loadingCount = Math.max(0, loadingCount + (on ? 1 : -1));
        if (on && texto) $('#loading-text').textContent = texto;
        $('#loading').classList.toggle('hidden', loadingCount === 0);
        if (loadingCount === 0) $('#loading-text').textContent = 'Carregando...';
    }

    async function comLoading(texto, fn) {
        loading(true, texto);
        try { return await fn(); } finally { loading(false); }
    }

    let alertTimer;
    function alerta(el, msg, tipo = 'error') {
        el.textContent = msg;
        el.className = 'alert ' + tipo;
        clearTimeout(alertTimer);
        if (tipo === 'success') alertTimer = setTimeout(() => el.classList.add('hidden'), 4000);
    }
    function limparAlerta(el) { el.classList.add('hidden'); }

    const appAlert = (msg, tipo) => { alerta($('#app-alert'), msg, tipo); window.scrollTo({ top: 0, behavior: 'smooth' }); };
    const authAlert = (msg, tipo) => alerta($('#auth-alert'), msg, tipo);

    function tratarErro(e, alvo = appAlert) {
        if (e instanceof ApiError && e.status === 401) return; // já redirecionado ao login
        alvo(e.message || 'Erro inesperado');
    }

    function esc(s) {
        return String(s == null ? '' : s).replace(/[&<>"']/g, (c) => ({
            '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;'
        }[c]));
    }

    function formatarData(v) {
        if (!v) return '—';
        const d = new Date(v);
        return isNaN(d) ? v : d.toLocaleString('pt-BR');
    }

    function trocarBotao(btn, ocupado) { if (btn) btn.disabled = ocupado; }

    // ------------------------------------------------------------------
    // Navegação entre telas
    // ------------------------------------------------------------------
    function mostrarAuth() {
        $('#view-app').classList.add('hidden');
        $('#view-auth').classList.remove('hidden');
    }

    function mostrarApp() {
        $('#view-auth').classList.add('hidden');
        $('#view-app').classList.remove('hidden');
        const payload = decodeJwt(getToken());
        $('#user-email').textContent = payload ? (payload.email || payload.sub || '') : '';
        limparAlerta($('#app-alert'));
        mostrarLista();
        carregarCategorias().then(() => carregarDocumentos(0));
    }

    function sessaoExpirada() {
        clearToken();
        mostrarAuth();
        selecionarAba('login');
        authAlert('Sua sessão expirou ou é inválida. Faça login novamente.');
    }

    function logout() {
        clearToken();
        mostrarAuth();
        selecionarAba('login');
        authAlert('Você saiu do Archive.', 'success');
    }

    function selecionarAba(aba) {
        $$('[data-auth-tab]').forEach((b) => b.classList.toggle('active', b.dataset.authTab === aba));
        $('#form-login').classList.toggle('hidden', aba !== 'login');
        $('#form-register').classList.toggle('hidden', aba !== 'register');
    }

    // ------------------------------------------------------------------
    // Autenticação
    // ------------------------------------------------------------------
    async function onLogin(ev) {
        ev.preventDefault();
        const f = ev.target;
        const btn = f.querySelector('button[type=submit]');
        limparAlerta($('#auth-alert'));
        trocarBotao(btn, true);
        try {
            const data = await comLoading('Entrando...', () => api('/auth/login', {
                method: 'POST', auth: false,
                body: { email: f.email.value.trim(), password: f.password.value }
            }));
            setToken(data.token);
            f.reset();
            mostrarApp();
        } catch (e) {
            authAlert(e.status === 401 ? 'E-mail ou senha inválidos.' : e.message);
        } finally {
            trocarBotao(btn, false);
        }
    }

    async function onRegister(ev) {
        ev.preventDefault();
        const f = ev.target;
        const btn = f.querySelector('button[type=submit]');
        const email = f.email.value.trim();
        const password = f.password.value;
        limparAlerta($('#auth-alert'));
        trocarBotao(btn, true);
        try {
            await comLoading('Criando conta...', () => api('/auth/register', {
                method: 'POST', auth: false,
                body: { name: f.name.value.trim(), email, password }
            }));
            // Login automático após cadastro
            const data = await comLoading('Entrando...', () => api('/auth/login', {
                method: 'POST', auth: false, body: { email, password }
            }));
            setToken(data.token);
            f.reset();
            mostrarApp();
            appAlert('Conta criada com sucesso. Bem-vindo ao Archive!', 'success');
        } catch (e) {
            authAlert(e.message);
        } finally {
            trocarBotao(btn, false);
        }
    }

    // ------------------------------------------------------------------
    // Categorias
    // ------------------------------------------------------------------
    async function carregarCategorias() {
        try {
            state.categorias = await api('/api/categorias') || [];
            renderCategorias();
        } catch (e) {
            tratarErro(e);
        }
    }

    function renderCategorias() {
        const ul = $('#lista-categorias');
        ul.innerHTML = state.categorias.map((c) => `
            <li>
                <span>${esc(c.nome)}</span>
                ${c.padrao
                    ? '<span class="tag-padrao">Padrão</span>'
                    : `<span><span class="tag-padrao">Personalizada</span>
                       <button type="button" class="btn small ghost" data-excluir-categoria="${c.id}" title="Excluir">&times;</button></span>`}
            </li>`).join('');

        $$('select[data-categorias]').forEach((sel) => {
            const modo = sel.dataset.categorias;
            const atual = sel.value;
            let opcoes = '';
            if (modo === 'todas') opcoes = '<option value="">Todas as Categorias</option>';
            if (modo === 'auto') opcoes = '<option value="">Deixar a IA escolher</option>';
            opcoes += state.categorias.map((c) =>
                `<option value="${c.id}">${esc(c.nome)}${c.padrao ? '' : ' (personalizada)'}</option>`).join('');
            sel.innerHTML = opcoes;
            if (atual && state.categorias.some((c) => String(c.id) === atual)) sel.value = atual;
        });
    }

    async function onCriarCategoria(ev) {
        ev.preventDefault();
        const f = ev.target;
        const nome = f.nome.value.trim();
        if (!nome) return;
        try {
            await comLoading('Criando Categoria...', () => api('/api/categorias', { method: 'POST', body: { nome } }));
            f.reset();
            await carregarCategorias();
            appAlert(`Categoria "${nome}" criada.`, 'success');
        } catch (e) {
            tratarErro(e);
        }
    }

    async function onExcluirCategoria(id) {
        const cat = state.categorias.find((c) => String(c.id) === String(id));
        if (!cat || !confirm(`Excluir a Categoria "${cat.nome}"?`)) return;
        try {
            await comLoading('Excluindo Categoria...', () => api('/api/categorias/' + id, { method: 'DELETE' }));
            await carregarCategorias();
            appAlert(`Categoria "${cat.nome}" excluída.`, 'success');
        } catch (e) {
            tratarErro(e);
        }
    }

    // ------------------------------------------------------------------
    // Documentos — listagem
    // ------------------------------------------------------------------
    function lerFiltros() {
        const f = $('#form-filtros');
        const filtros = {};
        if (f.q.value.trim()) filtros.q = f.q.value.trim();
        if (f.categoriaId.value) filtros.categoriaId = f.categoriaId.value;
        if (f.statusAnalise.value) filtros.statusAnalise = f.statusAnalise.value;
        return filtros;
    }

    async function carregarDocumentos(page) {
        const params = new URLSearchParams({ ...state.filtros, page: String(page), size: String(PAGE_SIZE) });
        const alvo = $('#lista-documentos');
        alvo.innerHTML = '<p class="empty">Carregando Documentos...</p>';
        try {
            const data = await api('/api/documentos?' + params.toString());
            const conteudo = (data && data.content) || [];
            // Suporta tanto a serialização direta de Page quanto o formato PagedModel ({ page: {...} })
            const meta = (data && data.page) || data || {};
            state.page = Number(meta.number != null ? meta.number : page);
            state.totalPages = Number(meta.totalPages || 0);
            const total = Number(meta.totalElements != null ? meta.totalElements : conteudo.length);
            renderDocumentos(conteudo, total);
        } catch (e) {
            alvo.innerHTML = '<p class="empty">Não foi possível carregar os Documentos.</p>';
            tratarErro(e);
        }
    }

    function renderDocumentos(docs, total) {
        const alvo = $('#lista-documentos');
        if (!docs.length) {
            alvo.innerHTML = '<p class="empty">Nenhum Documento encontrado.</p>';
        } else {
            alvo.innerHTML = `
                <table class="doc-table">
                    <thead><tr><th>Título</th><th>Categoria</th><th>Status</th><th>Criado em</th></tr></thead>
                    <tbody>
                    ${docs.map((d) => `
                        <tr data-doc-id="${d.id}">
                            <td><strong>${esc(d.titulo)}</strong>
                                <div class="resumo">${esc(truncar(d.resumo, 140))}</div>
                                ${(d.tags || []).map((t) => `<span class="chip">${esc(t)}</span>`).join('')}
                            </td>
                            <td>${esc(d.categoriaNome)}
                                ${d.categoriaSugerida ? `<div class="small sugerida">Sugerida: ${esc(d.categoriaSugerida)}</div>` : ''}
                            </td>
                            <td><span class="badge ${esc(d.statusAnalise)}">${esc(d.statusAnalise)}</span></td>
                            <td class="small">${esc(formatarData(d.criadoEm))}</td>
                        </tr>`).join('')}
                    </tbody>
                </table>`;
        }
        const totalPages = Math.max(state.totalPages, 1);
        $('#pager-info').textContent = `Página ${state.page + 1} de ${totalPages} — ${total} Documento(s)`;
        $('#btn-prev').disabled = state.page <= 0;
        $('#btn-next').disabled = state.page + 1 >= state.totalPages;
    }

    function truncar(s, n) {
        if (!s) return '';
        return s.length > n ? s.slice(0, n - 1) + '…' : s;
    }

    // ------------------------------------------------------------------
    // Documentos — envio
    // ------------------------------------------------------------------
    function atualizarRotuloTexto() {
        const temArquivo = $('#form-upload').arquivo.files.length > 0;
        $('#label-texto').textContent = temArquivo
            ? 'Orientação para a IA (opcional)'
            : 'Texto do Documento';
    }

    async function onEnviarDocumento(ev) {
        ev.preventDefault();
        const f = ev.target;
        const arquivo = f.arquivo.files[0];
        const texto = f.texto.value.trim();

        if (!arquivo && !texto) {
            appAlert('Informe um texto, um arquivo ou ambos para enviar o Documento.');
            return;
        }
        if (arquivo && arquivo.size > 25 * 1024 * 1024) {
            appAlert('Arquivo excede o limite máximo permitido de 25 MB');
            return;
        }

        const fd = new FormData();
        if (arquivo) fd.append('arquivo', arquivo);
        if (texto) fd.append('texto', texto);
        if (f.titulo.value.trim()) fd.append('titulo', f.titulo.value.trim());
        if (f.categoriaId.value) fd.append('categoriaId', f.categoriaId.value);

        const btn = f.querySelector('button[type=submit]');
        trocarBotao(btn, true);
        try {
            const doc = await comLoading('Extraindo texto e analisando com a IA local... isso pode levar alguns segundos.',
                () => api('/api/documentos', { method: 'POST', body: fd, form: true }));
            f.reset();
            atualizarRotuloTexto();
            const msg = doc.statusAnalise === 'PENDENTE_IA'
                ? `Documento "${doc.titulo}" salvo em contingência (PENDENTE_IA): a IA está indisponível. Use "Reanalisar" depois.`
                : `Documento "${doc.titulo}" catalogado (${doc.statusAnalise}).`;
            await carregarDocumentos(0);
            abrirDetalhe(doc);
            appAlert(msg, doc.statusAnalise === 'PENDENTE_IA' ? 'error' : 'success');
        } catch (e) {
            tratarErro(e);
        } finally {
            trocarBotao(btn, false);
        }
    }

    // ------------------------------------------------------------------
    // Documentos — detalhe / edição / ações
    // ------------------------------------------------------------------
    function mostrarLista() {
        state.documentoAtual = null;
        $('#panel-detalhe').classList.add('hidden');
        $('#panel-lista').classList.remove('hidden');
    }

    async function abrirDocumentoPorId(id) {
        try {
            const doc = await comLoading('Carregando Documento...', () => api('/api/documentos/' + id));
            abrirDetalhe(doc);
        } catch (e) {
            tratarErro(e);
        }
    }

    function abrirDetalhe(doc) {
        state.documentoAtual = doc;
        $('#panel-lista').classList.add('hidden');
        $('#panel-detalhe').classList.remove('hidden');

        $('#det-titulo').textContent = doc.titulo || '(sem título)';
        const st = $('#det-status');
        st.textContent = doc.statusAnalise;
        st.className = 'badge ' + doc.statusAnalise;
        $('#det-categoria').textContent = doc.categoriaNome || '—';
        $('#det-sugerida').innerHTML = doc.categoriaSugerida
            ? `<span class="sugerida">${esc(doc.categoriaSugerida)}</span>` : '<span class="muted">—</span>';
        $('#det-tags').innerHTML = (doc.tags && doc.tags.length)
            ? doc.tags.map((t) => `<span class="chip">${esc(t)}</span>`).join('') : '<span class="muted">—</span>';
        $('#det-tipo').textContent = doc.tipoEntrada || '—';
        $('#det-arquivo').textContent = doc.nomeArquivoOriginal || '—';
        $('#det-criado').textContent = formatarData(doc.criadoEm);
        $('#det-atualizado').textContent = formatarData(doc.atualizadoEm);
        $('#det-resumo').textContent = doc.resumo || '—';
        $('#det-conteudo').textContent = doc.conteudoExtraido || '';

        $('#btn-aceitar').classList.toggle('hidden', !doc.categoriaSugerida);
        $('#btn-aceitar').textContent = doc.categoriaSugerida
            ? `Aceitar sugestão: "${doc.categoriaSugerida}"` : 'Aceitar sugestão';
        $('#btn-reanalisar').classList.toggle('primary', doc.statusAnalise === 'PENDENTE_IA');

        const f = $('#form-editar');
        f.titulo.value = doc.titulo || '';
        f.resumo.value = doc.resumo || '';
        f.categoriaId.value = doc.categoriaId != null ? String(doc.categoriaId) : '';
        f.tags.value = (doc.tags || []).join(', ');
        window.scrollTo({ top: 0, behavior: 'smooth' });
    }

    async function onSalvarEdicao(ev) {
        ev.preventDefault();
        const doc = state.documentoAtual;
        if (!doc) return;
        const f = ev.target;
        const body = {
            titulo: f.titulo.value.trim(),
            resumo: f.resumo.value,
            categoriaId: f.categoriaId.value ? Number(f.categoriaId.value) : null,
            tags: f.tags.value.split(',').map((t) => t.trim()).filter(Boolean)
        };
        try {
            const atualizado = await comLoading('Salvando alterações...',
                () => api('/api/documentos/' + doc.id, { method: 'PUT', body }));
            abrirDetalhe(atualizado);
            carregarDocumentos(state.page);
            appAlert('Documento atualizado e marcado como REVISADO.', 'success');
        } catch (e) {
            tratarErro(e);
        }
    }

    async function onAceitarSugestao() {
        const doc = state.documentoAtual;
        if (!doc || !doc.categoriaSugerida) return;
        const nome = doc.categoriaSugerida;
        try {
            const atualizado = await comLoading('Aceitando sugestão...',
                () => api(`/api/documentos/${doc.id}/aceitar-sugestao`, { method: 'POST' }));
            await carregarCategorias();
            abrirDetalhe(atualizado);
            carregarDocumentos(state.page);
            appAlert(`Sugestão aceita: Documento vinculado à Categoria "${nome}" (REVISADO).`, 'success');
        } catch (e) {
            tratarErro(e);
        }
    }

    async function onReanalisar() {
        const doc = state.documentoAtual;
        if (!doc) return;
        try {
            const atualizado = await comLoading('Reanalisando com a IA local... isso pode levar alguns segundos.',
                () => api(`/api/documentos/${doc.id}/analisar`, { method: 'POST' }));
            abrirDetalhe(atualizado);
            carregarDocumentos(state.page);
            if (atualizado.statusAnalise === 'PENDENTE_IA') {
                appAlert('A IA local continua indisponível. O Documento permanece como PENDENTE_IA.');
            } else {
                appAlert('Documento reanalisado com sucesso.', 'success');
            }
        } catch (e) {
            tratarErro(e);
        }
    }

    async function onExcluirDocumento() {
        const doc = state.documentoAtual;
        if (!doc || !confirm(`Excluir o Documento "${doc.titulo}"? Esta ação não pode ser desfeita.`)) return;
        try {
            await comLoading('Excluindo Documento...', () => api('/api/documentos/' + doc.id, { method: 'DELETE' }));
            mostrarLista();
            await carregarDocumentos(state.page);
            appAlert('Documento excluído.', 'success');
        } catch (e) {
            tratarErro(e);
        }
    }

    // ------------------------------------------------------------------
    // Inicialização
    // ------------------------------------------------------------------
    function init() {
        $$('[data-auth-tab]').forEach((b) => b.addEventListener('click', () => {
            limparAlerta($('#auth-alert'));
            selecionarAba(b.dataset.authTab);
        }));
        $('#form-login').addEventListener('submit', onLogin);
        $('#form-register').addEventListener('submit', onRegister);
        $('#btn-logout').addEventListener('click', logout);

        $('#form-categoria').addEventListener('submit', onCriarCategoria);
        $('#lista-categorias').addEventListener('click', (ev) => {
            const btn = ev.target.closest('[data-excluir-categoria]');
            if (btn) onExcluirCategoria(btn.dataset.excluirCategoria);
        });

        $('#form-upload').addEventListener('submit', onEnviarDocumento);
        $('#form-upload').arquivo.addEventListener('change', atualizarRotuloTexto);

        $('#form-filtros').addEventListener('submit', (ev) => {
            ev.preventDefault();
            state.filtros = lerFiltros();
            carregarDocumentos(0);
        });
        $('#form-filtros').statusAnalise.addEventListener('change', () => {
            state.filtros = lerFiltros();
            carregarDocumentos(0);
        });
        $('#form-filtros').categoriaId.addEventListener('change', () => {
            state.filtros = lerFiltros();
            carregarDocumentos(0);
        });
        $('#btn-limpar-filtros').addEventListener('click', () => {
            $('#form-filtros').reset();
            state.filtros = {};
            carregarDocumentos(0);
        });
        $('#btn-prev').addEventListener('click', () => carregarDocumentos(state.page - 1));
        $('#btn-next').addEventListener('click', () => carregarDocumentos(state.page + 1));
        $('#lista-documentos').addEventListener('click', (ev) => {
            const tr = ev.target.closest('[data-doc-id]');
            if (tr) abrirDocumentoPorId(tr.dataset.docId);
        });

        $('#btn-voltar').addEventListener('click', mostrarLista);
        $('#form-editar').addEventListener('submit', onSalvarEdicao);
        $('#btn-aceitar').addEventListener('click', onAceitarSugestao);
        $('#btn-reanalisar').addEventListener('click', onReanalisar);
        $('#btn-excluir').addEventListener('click', onExcluirDocumento);

        const token = getToken();
        if (tokenValido(token)) {
            mostrarApp();
        } else {
            if (token) {
                clearToken();
                authAlert('Sua sessão expirou. Faça login novamente.');
            }
            mostrarAuth();
            selecionarAba('login');
        }
    }

    document.addEventListener('DOMContentLoaded', init);
})();
