(function () {
  const form = document.getElementById('formHistorico');
  const emailInput = document.getElementById('emailInput');
  const botao = document.getElementById('btnConsultar');
  const status = document.getElementById('status');
  const corpo = document.getElementById('corpoHistorico');
  const formatoMoeda = new Intl.NumberFormat('pt-BR', {
    style: 'currency',
    currency: 'BRL'
  });
  const formatoQuantidade = new Intl.NumberFormat('pt-BR', {
    maximumFractionDigits: 8
  });

  emailInput.value = sessionStorage.getItem('emailCarteiraHistorico') || '';

  function adicionarCelula(linha, texto, classe, rowSpan) {
    const celula = document.createElement('td');
    celula.textContent = texto;
    if (classe) celula.className = classe;
    if (rowSpan > 1) celula.rowSpan = rowSpan;
    linha.appendChild(celula);
  }

  function formatarData(data) {
    const [ano, mes, dia] = data.split('-');
    return `${dia}/${mes}/${ano}`;
  }

  function renderizarSnapshots(snapshots) {
    corpo.replaceChildren();

    snapshots.forEach(snapshot => {
      const ativos = snapshot.ativos || [];
      const quantidadeLinhas = Math.max(ativos.length, 1);

      if (ativos.length === 0) {
        const linha = document.createElement('tr');
        adicionarCelula(linha, formatarData(snapshot.dataSnapshot), 'snapshot-cell');
        adicionarCelula(linha, 'Nenhum ativo registrado');
        adicionarCelula(linha, '—', 'num');
        adicionarCelula(linha, '—', 'num');
        adicionarCelula(linha, formatoMoeda.format(Number(snapshot.valorTotal)), 'num snapshot-cell total-cell');
        corpo.appendChild(linha);
        return;
      }

      ativos.forEach((ativo, indice) => {
        const linha = document.createElement('tr');
        if (indice === 0) {
          adicionarCelula(linha, formatarData(snapshot.dataSnapshot), 'snapshot-cell', quantidadeLinhas);
        }
        adicionarCelula(linha, ativo.ticker);
        adicionarCelula(linha, formatoQuantidade.format(Number(ativo.quantidade)), 'num');
        adicionarCelula(linha, formatoMoeda.format(Number(ativo.valor)), 'num');
        if (indice === 0) {
          adicionarCelula(
            linha,
            formatoMoeda.format(Number(snapshot.valorTotal)),
            'num snapshot-cell total-cell',
            quantidadeLinhas
          );
        }
        corpo.appendChild(linha);
      });
    });
  }

  async function carregarHistorico(email) {
    botao.disabled = true;
    status.classList.remove('error');
    status.textContent = 'Carregando histórico...';
    corpo.replaceChildren();

    try {
      const resposta = await fetch('/api/carteira/snapshots?email=' + encodeURIComponent(email));
      if (!resposta.ok) throw new Error('HTTP ' + resposta.status);

      const snapshots = await resposta.json();
      if (!Array.isArray(snapshots)) throw new Error('Resposta inválida do servidor.');

      if (snapshots.length === 0) {
        status.textContent = 'Nenhum snapshot registrado para esta carteira.';
        return;
      }

      renderizarSnapshots(snapshots);
      status.textContent = `${snapshots.length} registro(s) de patrimônio encontrados.`;
    } catch (erro) {
      status.classList.add('error');
      status.textContent = 'Não foi possível carregar o histórico: ' + erro.message;
    } finally {
      botao.disabled = false;
    }
  }

  form.addEventListener('submit', evento => {
    evento.preventDefault();
    const email = emailInput.value.trim();
    sessionStorage.setItem('emailCarteiraHistorico', email);
    carregarHistorico(email);
  });

  if (emailInput.value) carregarHistorico(emailInput.value);
})();
