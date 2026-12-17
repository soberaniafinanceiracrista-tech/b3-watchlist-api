(function () {
    const cardTabela = document.getElementById('tabelaCorpo')?.closest('.card');
    if (!cardTabela) return;

    const painel = document.createElement('section');
    painel.style.cssText = 'margin-bottom:16px;padding-bottom:14px;border-bottom:1px solid #eee;';
    painel.innerHTML = `
        <div style="display:flex;align-items:center;justify-content:space-between;gap:12px;flex-wrap:wrap;">
            <div>
                <strong>Acompanhamento da carteira</strong>
                <div class="info-text">Salva os valores e as quantidades dos ativos exatamente como estão exibidos. Um segundo comando no mesmo dia cancela o snapshot.</div>
            </div>
            <button type="button" id="btnSnapshot">Registrar snapshot de hoje</button>
        </div>
        <div id="snapshotHistorico" style="margin-top:12px;"></div>`;
    cardTabela.insertBefore(painel, cardTabela.querySelector('.resumo-header'));

    const btn = document.getElementById('btnSnapshot');
    const emailInput = document.getElementById('emailInput');

    function atualizarEstadoBotao() {
        btn.disabled = !emailInput.value.trim() || !carteiraAtual?.length;
    }

    const renderizarOriginal = window.renderizarCarteira;
    if (typeof renderizarOriginal === 'function') {
        window.renderizarCarteira = function (resumo, permiteExcluir) {
            renderizarOriginal(resumo, permiteExcluir);
            atualizarEstadoBotao();
        };
    }

    async function carregarHistorico() {
        const email = emailInput.value.trim();
        const container = document.getElementById('snapshotHistorico');
        if (!email) {
            container.innerHTML = '<span class="info-text">Informe o e-mail e carregue a carteira para consultar o histórico.</span>';
            return;
        }

        try {
            const resp = await fetch('/api/carteira/snapshots?email=' + encodeURIComponent(email));
            if (!resp.ok) throw new Error('HTTP ' + resp.status);
            const snapshots = await resp.json();

            if (!snapshots.length) {
                container.innerHTML = '<span class="info-text">Nenhum snapshot registrado ainda.</span>';
                return;
            }

            container.innerHTML = '<strong style="font-size:.9rem">Histórico</strong>' +
                '<table style="margin-top:6px"><thead><tr><th>Data</th><th class="num">Patrimônio registrado</th><th>Ativos (quantidade × valor)</th></tr></thead><tbody>' +
                snapshots.map(s => '<tr><td>' + new Date(s.dataSnapshot + 'T12:00:00').toLocaleDateString('pt-BR') +
                    '</td><td class="num">' + formatarMoeda(s.valorTotal) + '</td><td>' +
                    s.ativos.map(a => a.ticker + ': ' + formatarQuantidade(a.quantidade) + ' × ' + formatarMoeda(a.valor)).join(' · ') +
                    '</td></tr>').join('') +
                '</tbody></table>';
        } catch (e) {
            container.innerHTML = '<span class="info-text">Não foi possível carregar o histórico: ' + e.message + '</span>';
        }
    }

    btn.addEventListener('click', async () => {
        const email = emailInput.value.trim();
        const ativos = carteiraAtual || [];

        if (!email || !ativos.length) {
            alert('Carregue uma carteira salva antes de registrar o snapshot.');
            return;
        }
        if (ativos.some(a => a.valorTotal == null || a.quantidade == null)) {
            alert('Não é possível registrar o snapshot: há ativos sem cotação ou quantidade carregada.');
            return;
        }
        if (!confirm('Registrar o snapshot de hoje? Se já existir um, este comando irá cancelá-lo.')) return;

        btn.disabled = true;
        try {
            const resp = await fetch('/api/carteira/snapshots', {
                method: 'POST',
                headers: { 'Content-Type': 'application/json' },
                body: JSON.stringify({
                    email,
                    ativos: ativos.map(a => ({
                        ticker: a.ticker,
                        quantidade: a.quantidade,
                        valor: a.valorTotal
                    }))
                })
            });

            if (!resp.ok) {
                const detalhe = await resp.text();
                throw new Error('HTTP ' + resp.status + (detalhe ? ': ' + detalhe : ''));
            }

            const resultado = await resp.json();
            alert(resultado.mensagem);
            await carregarHistorico();
        } catch (e) {
            alert('Erro ao registrar/cancelar snapshot: ' + e.message);
        } finally {
            atualizarEstadoBotao();
        }
    });

    emailInput.addEventListener('change', carregarHistorico);
    carregarHistorico();
    atualizarEstadoBotao();
})();
