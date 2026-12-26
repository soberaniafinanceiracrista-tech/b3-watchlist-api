/**
 * ============================================================================
 * CONFIGURAÇÕES E ESTADO GLOBAL DO JOGO
 * ============================================================================
 */
const CONFIG = {
  TOTAL_CARTAS: 12,
  TENTATIVAS_INICIAIS: 7,
  PONTOS_POR_ACERTO: 2,
  BONUS_POR_TENTATIVA: 5,
  TEMPO_LIMITE_BONUS_SEG: 100, // Acima de 100s o bônus de tempo zera
  TEMPO_PREVIEW_INICIAL_MS: 2800, // Tempo que as cartas ficam visíveis ao começar
  API_CAES_URL: "https://dog.ceo//api/breeds/image/random/"
};

// Lista fixa de avatares prontos (estrutura preparada para aceitar URLs no futuro)
const AVATARES_DISPONIVEIS = [
  { id: "dog1", tipo: "emoji", valor: "🐶" },
  { id: "dog2", tipo: "emoji", valor: "🐕" },
  { id: "poodle", tipo: "emoji", valor: "🐩" },
  { id: "fox", tipo: "emoji", valor: "🦊" },
  { id: "wolf", tipo: "emoji", valor: "🐺" },
  { id: "paw", tipo: "emoji", valor: "🐾" },
  { id: "bone", tipo: "emoji", valor: "🦴" },
  { id: "crown", tipo: "emoji", valor: "👑" }
];

// Estado único da partida atual
let estado = {
  modo: "pares",
  cartas: [],
  selecionadas: [],
  alvoAtual: null,
  filaAlvos: [],
  tentativas: CONFIG.TENTATIVAS_INICIAIS,
  pontos: 0,
  bloqueado: false,
  usouEspiar: false,
  avatarSelecionado: AVATARES_DISPONIVEIS[0].id,
  inicioCronometro: null,  // Timestamp (ms) de quando o jogador começou a clicar
  tempoDecorridoSeg: 0,   // Tempo total gasto em segundos (ex: 14.3)
  timerInterval: null      // Referência do setInterval para atualizar o HUD
};

/**
 * ============================================================================
 * INICIALIZAÇÃO E NAVEGAÇÃO ENTRE TELAS
 * ============================================================================
 */
document.addEventListener("DOMContentLoaded", () => {
  renderizarSeletorAvatares();
  carregarRankingsIniciais();
});

function alternarTela(idTela) {
  document.querySelectorAll(".tela").forEach(tela => tela.classList.remove("ativa"));
  document.getElementById(idTela).classList.add("ativa");
}

function voltarInicio() {
  document.getElementById("modal-fim").classList.add("oculto");
  alternarTela("tela-inicial");
  carregarRankingsIniciais();
}

function reiniciarPartidaAtual() {
  document.getElementById("modal-fim").classList.add("oculto");
  iniciarPartida(estado.modo);
}

// Controle de Perfil
const API_JOGADORES_URL = "/api/games/jogadores";

// Carrega perfil salvo no navegador ao abrir a página
let perfilAtual = JSON.parse(localStorage.getItem("memoria_perfil") || "null");

document.addEventListener("DOMContentLoaded", () => {
  renderizarSeletorAvatares();
  atualizarBarraPerfil();
  carregarRankingsIniciais();
});

function atualizarBarraPerfil() {
  const boxDeslogado = document.getElementById("perfil-deslogado");
  const boxLogado = document.getElementById("perfil-logado");

  if (perfilAtual) {
    const av = AVATARES_DISPONIVEIS.find(a => a.id === perfilAtual.avatar);
    document.getElementById("perfil-logado-texto").textContent = `${av ? av.valor : "🐾"} ${perfilAtual.nome}`;
    boxDeslogado.classList.add("oculto");
    boxLogado.classList.remove("oculto");
    estado.avatarSelecionado = perfilAtual.avatar;
  } else {
    boxDeslogado.classList.remove("oculto");
    boxLogado.classList.add("oculto");
  }
}

async function autenticarJogador(acao) {
  const nome = document.getElementById("login-nome").value.trim();
  const pin = document.getElementById("login-pin").value.trim();

  if (!nome || !/^\d{4}$/.test(pin)) {
    alert("Informe seu nome e um PIN numérico de exatamente 4 dígitos.");
    return;
  }

  try {
    const resp = await fetch(`${API_JOGADORES_URL}/${acao}`, {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify({ nome, pin, avatar: estado.avatarSelecionado })
    });
    const dados = await resp.json();

    if (!resp.ok) {
      alert(dados.erro || "Não foi possível autenticar.");
      return;
    }

    perfilAtual = dados;
    localStorage.setItem("memoria_perfil", JSON.stringify(perfilAtual));
    document.getElementById("login-nome").value = "";
    document.getElementById("login-pin").value = "";
    atualizarBarraPerfil();
  } catch (e) {
    alert("Erro de comunicação com o servidor.");
  }
}

function sairPerfil() {
  perfilAtual = null;
  localStorage.removeItem("memoria_perfil");
  atualizarBarraPerfil();
}


/**
 * ============================================================================
 * PREPARAÇÃO DA PARTIDA E BUSCA DE FOTOS NA DOG CEO API
 * ============================================================================
 */
async function iniciarPartida(modoEscolhido) {
    pararCronometro(); // Limpa timer anterior caso o jogador reinicie no meio
    estado.inicioCronometro = null;
    estado.tempoDecorridoSeg = 0;
    document.getElementById("hud-tempo").textContent = "0.0s";

  // Reseta todo o estado para uma nova partida
  estado = {
    modo: modoEscolhido,
    cartas: [],
    selecionadas: [],
    alvoAtual: null,
    filaAlvos: [],
    tentativas: CONFIG.TENTATIVAS_INICIAIS,
    pontos: 0,
    bloqueado: true,
    usouEspiar: false,
    avatarSelecionado: estado.avatarSelecionado
    
  };

  alternarTela("tela-jogo");
  atualizarHUD();
  exibirFeedback("Buscando fotos de cães...", "");
  document.getElementById("btn-espiar").disabled = false;

  // Mostra ou esconde o painel superior de carta alvo conforme o modo
  const painelAlvo = document.getElementById("painel-alvo");
  if (estado.modo === "alvo") {
    painelAlvo.classList.remove("oculto");
  } else {
    painelAlvo.classList.add("oculto");
  }

  // Modo "pares" precisa de 6 fotos (duplicadas = 12). Modo "alvo" precisa de 12 fotos únicas.
  const qtdFotosNecessarias = estado.modo === "pares" ? 6 : 12;
  const urlsFotos = await buscarFotosCaes(qtdFotosNecessarias);

  montarBaralho(urlsFotos);
  renderizarTabuleiro();

  // Se for Modo 2, define a primeira carta alvo
  if (estado.modo === "alvo") {
    estado.filaAlvos = embaralharArray([...estado.cartas]);
    definirProximoAlvo();
  }

  // Revela todas as cartas por alguns segundos no início para memorização
  revelarTemporariamente(CONFIG.TEMPO_PREVIEW_INICIAL_MS);
}

async function buscarFotosCaes(quantidade) {
  try {
    const resposta = await fetch(`${CONFIG.API_CAES_URL}${quantidade}`);
    const dados = await resposta.json();
    if (dados.status === "success" && Array.isArray(dados.message)) {
      return dados.message;
    }
    throw new Error("Formato inválido da Dog API");
  } catch (erro) {
    console.warn("Falha ao buscar imagens online, usando fallback:", erro);
    // Fallback seguro caso a API externa oscile durante testes
    return Array.from({ length: quantidade }, (_, i) =>
      `https://placedog.net{i + 1}`
    );
  }
}

function montarBaralho(urlsFotos) {
  let listaBase = [];

  if (estado.modo === "pares") {
    // Cria 6 pares (cada foto ganha um parId de 0 a 5)
    urlsFotos.forEach((url, index) => {
      listaBase.push({ parId: index, imgUrl: url, encontrada: false });
      listaBase.push({ parId: index, imgUrl: url, encontrada: false });
    });
  } else {
    // Cria 12 cartas distintas (cada foto ganha um parId de 0 a 11)
    urlsFotos.forEach((url, index) => {
      listaBase.push({ parId: index, imgUrl: url, encontrada: false });
    });
  }

  // Embaralha e atribui um identificador único (uid) de posição no tabuleiro
  estado.cartas = embaralharArray(listaBase).map((carta, posicao) => ({
    ...carta,
    uid: `carta-${posicao}`
  }));
}

/**
 * ============================================================================
 * RENDERIZAÇÃO DO TABULEIRO E ANIMAÇÕES
 * ============================================================================
 */
function renderizarTabuleiro() {
  const tabuleiroEl = document.getElementById("tabuleiro");
  tabuleiroEl.innerHTML = "";

  estado.cartas.forEach(carta => {
    const cartaEl = document.createElement("div");
    cartaEl.className = "carta";
    cartaEl.id = carta.uid;
    cartaEl.onclick = () => aoClicarNaCarta(carta.uid);

    cartaEl.innerHTML = `
      <div class="carta-interna">
        <div class="carta-verso">?</div>
        <div class="carta-frente">
          <img src="${carta.imgUrl}" alt="Cão" loading="lazy">
        </div>
      </div>
    `;

    tabuleiroEl.appendChild(cartaEl);
  });
}

function revelarTemporariamente(duracaoMs) {
  estado.bloqueado = true;
  exibirFeedback("Memorize as posições!", "");

  // Vira todas as cartas para cima
  estado.cartas.forEach(carta => {
    document.getElementById(carta.uid).classList.add("virada");
  });

  // Esconde novamente apenas as cartas que ainda não foram acertadas
  setTimeout(() => {
    estado.cartas.forEach(carta => {
      if (!carta.encontrada) {
        document.getElementById(carta.uid).classList.remove("virada");
      }
    });
    estado.bloqueado = false;
    exibirFeedback("Sua vez!", "");
    // Inicia o cronômetro exatamente quando o tabuleiro fecha pela primeira vez
    if (!estado.inicioCronometro) {
      iniciarCronometro();
    }
  }, duracaoMs);

}

// Funções de controle do cronômetro
function iniciarCronometro() {
  estado.inicioCronometro = performance.now();
  estado.timerInterval = setInterval(() => {
    const agora = performance.now();
    estado.tempoDecorridoSeg = Number(((agora - estado.inicioCronometro) / 1000).toFixed(1));
    document.getElementById("hud-tempo").textContent = `${estado.tempoDecorridoSeg.toFixed(1)}s`;
  }, 100);
}

function pararCronometro() {
  if (estado.timerInterval) {
    clearInterval(estado.timerInterval);
    estado.timerInterval = null;
  }
  if (estado.inicioCronometro) {
    const agora = performance.now();
    estado.tempoDecorridoSeg = Number(((agora - estado.inicioCronometro) / 1000).toFixed(1));
  }
}


function espiarCartas() {
  if (estado.usouEspiar || estado.bloqueado) return;
  estado.usouEspiar = true;
  document.getElementById("btn-espiar").disabled = true;
  revelarTemporariamente(2500);
}

/**
 * ============================================================================
 * REGRAS DE JOGADA (MODO 1: PARES | MODO 2: CAÇA AO ALVO)
 * ============================================================================
 */
function aoClicarNaCarta(uid) {
  if (estado.bloqueado) return;

  const carta = estado.cartas.find(c => c.uid === uid);
  if (!carta || carta.encontrada) return;

  // Evita clicar duas vezes na mesma carta já virada
  if (estado.selecionadas.some(c => c.uid === uid)) return;

  // Vira visualmente a carta clicada
  document.getElementById(uid).classList.add("virada");

  if (estado.modo === "pares") {
    processarJogadaPares(carta);
  } else {
    processarJogadaAlvo(carta);
  }
}

// --- Lógica do Modo 1: Pares Clássicos ---
function processarJogadaPares(carta) {
  estado.selecionadas.push(carta);

  // Primeira carta do par: apenas aguarda a segunda
  if (estado.selecionadas.length < 2) return;

  const [primeira, segunda] = estado.selecionadas;
  estado.bloqueado = true;

  if (primeira.parId === segunda.parId) {
    // Acertou o par
    primeira.encontrada = true;
    segunda.encontrada = true;
    document.getElementById(primeira.uid).classList.add("encontrada");
    document.getElementById(segunda.uid).classList.add("encontrada");

    estado.pontos += CONFIG.PONTOS_POR_ACERTO;
    estado.selecionadas = [];
    estado.bloqueado = false;
    exibirFeedback("Par encontrado! +2 pontos", "acerto");
    atualizarHUD();
    verificarFimDeJogo();
  } else {
    // Errou o par: desvira ambas após breve pausa
    estado.tentativas--;
    exibirFeedback("Não foi dessa vez!", "erro");
    atualizarHUD();

    setTimeout(() => {
      document.getElementById(primeira.uid).classList.remove("virada");
      document.getElementById(segunda.uid).classList.remove("virada");
      estado.selecionadas = [];
      estado.bloqueado = false;
      verificarFimDeJogo();
    }, 750);
  }
}

// --- Lógica do Modo 2: Caça ao Alvo ---
function processarJogadaAlvo(carta) {
  estado.bloqueado = true;

  if (carta.parId === estado.alvoAtual.parId) {
    // Acertou a carta correspondente ao alvo do topo
    carta.encontrada = true;
    document.getElementById(carta.uid).classList.add("encontrada");

    estado.pontos += CONFIG.PONTOS_POR_ACERTO;
    exibirFeedback("Acertou o alvo! +2 pontos", "acerto");
    atualizarHUD();

    if (!verificarFimDeJogo()) {
      definirProximoAlvo();
      estado.bloqueado = false;
    }
  } else {
    // Errou: oculta a carta clicada novamente e mantém o mesmo alvo
    estado.tentativas--;
    exibirFeedback("Carta errada! Tente novamente", "erro");
    atualizarHUD();

    setTimeout(() => {
      document.getElementById(carta.uid).classList.remove("virada");
      estado.bloqueado = false;
      verificarFimDeJogo();
    }, 750);
  }
}

function definirProximoAlvo() {
  if (estado.filaAlvos.length === 0) return;
  estado.alvoAtual = estado.filaAlvos.pop();
  document.getElementById("img-carta-alvo").src = estado.alvoAtual.imgUrl;
}

/**
 * ============================================================================
 * PONTUAÇÃO, FIM DE JOGO E PREPARAÇÃO DO RECORDE
 * ============================================================================
 */
function verificarFimDeJogo() {
  const todasEncontradas = estado.cartas.every(c => c.encontrada);
  const semTentativas = estado.tentativas <= 0;

  if (todasEncontradas) {
    // Aplica bônus por tentativas restantes apenas na vitória
    pararCronometro();
    
    // Bônus pelas tentativas que sobraram
    const bonus = estado.tentativas * CONFIG.BONUS_POR_TENTATIVA;
    
    // Bônus por velocidade: (100 - tempo gasto), arredondado e nunca menor que 0
    const tempoInteiro = Math.round(estado.tempoDecorridoSeg);
    const bonusTempo = Math.max(0, CONFIG.TEMPO_LIMITE_BONUS_SEG - tempoInteiro);
    
    estado.pontos += bonus;
    atualizarHUD();
    lancarConfetes();
    abrirModalFim(true, `Você encontrou todas! (Bônus: +${bonus} pts)`);
    return true;
  }

  if (semTentativas) {
    pararCronometro();
    abrirModalFim(false, "Suas tentativas acabaram.");
    return true;
  }

  return false;
}


function abrirModalFim(venceu, mensagem) {
  estado.bloqueado = true;
  estado.completouDesafio = venceu;

  document.getElementById("modal-titulo").textContent = venceu ? "🎉 Parabéns, você venceu!" : "😢 Fim de Jogo";
  document.getElementById("modal-descricao").textContent = mensagem;
  document.getElementById("modal-pontos").textContent = estado.pontos;

  const modalTempoEl = document.getElementById("modal-tempo");
  if (venceu) {
    modalTempoEl.textContent = `⏱️ Tempo de conclusão: ${estado.tempoDecorridoSeg.toFixed(1)}s`;
    modalTempoEl.classList.remove("oculto");
  } else {
    modalTempoEl.classList.add("oculto");
  }

  const inputNome = document.getElementById("input-nome");
  const inputPin = document.getElementById("input-pin-recorde");
  const labelPin = document.querySelector("label[for='input-pin-recorde']");
  const seletorAvatares = document.getElementById("seletor-avatares");

  if (perfilAtual) {
    // Sincroniza e trava o avatar e nome do perfil logado para evitar troca acidental
    estado.avatarSelecionado = perfilAtual.avatar;
    renderizarSeletorAvatares();
    inputNome.value = perfilAtual.nome;
    inputNome.readOnly = true;
    inputPin.classList.add("oculto");
    if (labelPin) labelPin.classList.add("oculto");
    seletorAvatares.style.pointerEvents = "none";
    seletorAvatares.style.opacity = "0.75";
  } else {
    renderizarSeletorAvatares();
    inputNome.value = "";
    inputNome.readOnly = false;
    inputPin.value = "";
    inputPin.classList.remove("oculto");
    if (labelPin) labelPin.classList.remove("oculto");
    seletorAvatares.style.pointerEvents = "auto";
    seletorAvatares.style.opacity = "1";
  }

  document.getElementById("form-recorde").classList.remove("oculto");
  document.getElementById("modal-fim").classList.remove("oculto");
}



function renderizarSeletorAvatares() {
  const container = document.getElementById("seletor-avatares");
  container.innerHTML = "";

  AVATARES_DISPONIVEIS.forEach(avatar => {
    const btn = document.createElement("button");
    btn.type = "button";
    btn.className = `avatar-opcao ${avatar.id === estado.avatarSelecionado ? "selecionado" : ""}`;
    btn.textContent = avatar.valor;
    btn.onclick = () => {
      estado.avatarSelecionado = avatar.id;
      document.querySelectorAll(".avatar-opcao").forEach(el => el.classList.remove("selecionado"));
      btn.classList.add("selecionado");
    };
    container.appendChild(btn);
  });
}

//Modal Controle de edição de jogador e de exclusão de perfil
let avatarEdicaoSelecionado = null;

function abrirModalPerfil() {
  if (!perfilAtual) return;
  document.getElementById("edit-nome").value = perfilAtual.nome;
  document.getElementById("edit-pin").value = "";
  avatarEdicaoSelecionado = perfilAtual.avatar;

  const container = document.getElementById("edit-seletor-avatares");
  container.innerHTML = "";
  AVATARES_DISPONIVEIS.forEach(avatar => {
    const btn = document.createElement("button");
    btn.type = "button";
    btn.className = `avatar-opcao ${avatar.id === avatarEdicaoSelecionado ? "selecionado" : ""}`;
    btn.textContent = avatar.valor;
    btn.onclick = () => {
      avatarEdicaoSelecionado = avatar.id;
      container.querySelectorAll(".avatar-opcao").forEach(el => el.classList.remove("selecionado"));
      btn.classList.add("selecionado");
    };
    container.appendChild(btn);
  });

  document.getElementById("modal-perfil").classList.remove("oculto");
}

function fecharModalPerfil() {
  document.getElementById("modal-perfil").classList.add("oculto");
}

async function salvarAlteracoesPerfil(evento) {
  evento.preventDefault();
  if (!perfilAtual) return;

  const novoNome = document.getElementById("edit-nome").value.trim();
  const pinAtual = document.getElementById("edit-pin").value.trim();

  try {
    const resp = await fetch(`${API_JOGADORES_URL}/${perfilAtual.id}`, {
      method: "PUT",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify({
        pinAtual,
        novoNome,
        novoAvatar: avatarEdicaoSelecionado
      })
    });
    const dados = await resp.json();

    if (!resp.ok) {
      alert(dados.erro || "Não foi possível atualizar o perfil.");
      return;
    }

    perfilAtual = dados;
    localStorage.setItem("memoria_perfil", JSON.stringify(perfilAtual));
    atualizarBarraPerfil();
    fecharModalPerfil();
    alert("Perfil atualizado com sucesso!");
  } catch (e) {
    alert("Erro de comunicação ao atualizar perfil.");
  }
}

async function confirmarExclusaoConta() {
  if (!perfilAtual) return;
  const pinAtual = document.getElementById("edit-pin").value.trim();

  if (!/^\d{4}$/.test(pinAtual)) {
    alert("Digite seu PIN de 4 dígitos no campo acima para confirmar a exclusão.");
    document.getElementById("edit-pin").focus();
    return;
  }

  if (!confirm(`Tem certeza que deseja excluir permanentemente o perfil "${perfilAtual.nome}"?`)) {
    return;
  }

  try {
    const resp = await fetch(`${API_JOGADORES_URL}/${perfilAtual.id}?pin=${encodeURIComponent(pinAtual)}`, {
      method: "DELETE"
    });

    if (!resp.ok) {
      const dados = await resp.json();
      alert(dados.erro || "PIN incorreto ou erro ao excluir conta.");
      return;
    }

    sairPerfil();
    fecharModalPerfil();
    alert("Conta excluída com sucesso.");
  } catch (e) {
    alert("Erro ao tentar excluir a conta.");
  }
}





// Gancho pronto para o Passo 2 (envio POST para o Spring Boot / Supabase)

const API_RANKING_URL = "/api/games/ranking";

// Envia o placar ao finalizar o formulário da modal
async function prepararEnvioRecorde(evento) {
  evento.preventDefault();
  const botaoSalvar = evento.target.querySelector("button[type='submit']");
  botaoSalvar.disabled = true;
  botaoSalvar.textContent = "Salvando...";
  const nomeDigitado = document.getElementById("input-nome").value.trim();
  const pinDigitado = document.getElementById("input-pin-recorde").value.trim();

  try {
    // Se ainda não está logado mas digitou um PIN de 4 dígitos, tenta logar ou criar o perfil antes
    if (!perfilAtual && /^\d{4}$/.test(pinDigitado)) {
      let respPerfil = await fetch(`${API_JOGADORES_URL}/login`, {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify({ nome: nomeDigitado, pin: pinDigitado, avatar: estado.avatarSelecionado })
      });

      // Se não existia, cadastra o novo perfil com esse PIN
      if (respPerfil.status === 401) {
        respPerfil = await fetch(`${API_JOGADORES_URL}/cadastrar`, {
          method: "POST",
          headers: { "Content-Type": "application/json" },
          body: JSON.stringify({ nome: nomeDigitado, pin: pinDigitado, avatar: estado.avatarSelecionado })
        });
      }

      if (respPerfil.ok) {
        perfilAtual = await respPerfil.json();
        localStorage.setItem("memoria_perfil", JSON.stringify(perfilAtual));
        atualizarBarraPerfil();
      } else {
        const erroPerfil = await respPerfil.json();
        alert(erroPerfil.erro || "PIN incorreto para este nome já cadastrado.");
        return;
      }
    }


  const payload = {
      jogadorId: perfilAtual ? perfilAtual.id : null,
      nome: perfilAtual ? perfilAtual.nome : nomeDigitado,
      avatar: estado.avatarSelecionado,
      modoJogo: estado.modo,
      pontuacao: estado.pontos,
      completou: estado.completouDesafio,
      tempoSegundos: estado.completouDesafio ? estado.tempoDecorridoSeg : null
    };

    const resposta = await fetch(API_RANKING_URL, {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify(payload)
    });

    if (!resposta.ok) throw new Error(`Erro HTTP ${resposta.status}`);

    voltarInicio();
  } catch (erro) {
    console.error("Erro ao salvar pontuação:", erro);
    alert("Não foi possível salvar a pontuação agora.");
  } finally {
    botaoSalvar.disabled = false;
    botaoSalvar.textContent = "💾 Salvar Pontuação";
  }
}

// Busca os Top 5 (Dia e Geral) e preenche os placares da tela inicial
async function carregarRankingsIniciais() {
  const listaDia = document.getElementById("lista-ranking-dia");
  const listaGeral = document.getElementById("lista-ranking-geral");

  try {
    const resposta = await fetch(API_RANKING_URL);
    if (!resposta.ok) throw new Error(`Erro HTTP ${resposta.status}`);

    const dados = await resposta.json();
    renderizarListaRanking(listaDia, dados.topDia);
    renderizarListaRanking(listaGeral, dados.topGeral);
  } catch (erro) {
    console.warn("Não foi possível carregar o ranking:", erro);
    listaDia.innerHTML = `<li class="ranking-vazio">Erro ao carregar placar</li>`;
    listaGeral.innerHTML = `<li class="ranking-vazio">Erro ao carregar placar</li>`;
  }
}

function renderizarListaRanking(elementoUl, itens) {
  if (!itens || itens.length === 0) {
    elementoUl.innerHTML = `<li class="ranking-vazio">Nenhum recorde registrado ainda</li>`;
    return;
  }

  elementoUl.innerHTML = itens.map((item, idx) => {
    const avatarObj = AVATARES_DISPONIVEIS.find(a => a.id === item.avatar);
    const iconeAvatar = avatarObj ? avatarObj.valor : "🐾";
    const nomeModo = item.modoJogo === "pares" ? "Pares" : "Alvo";
    const dataFormatada = new Date(item.criadoEm).toLocaleDateString("pt-BR", {
      day: "2-digit",
      month: "2-digit"
    });
    const detalheTempo = item.tempoSegundos != null ? ` • ${Number(item.tempoSegundos).toFixed(1)}s` : "";

    return `
      <li>
        <span>
          <strong>#${idx + 1}</strong> ${iconeAvatar} ${item.nome}
          <small style="color:#64748b">(${nomeModo} • ${dataFormatada}${detalheTempo})</small>
        </span>
        <strong>${item.pontuacao} pts</strong>
      </li>
    `;
  }).join("");
}


/**
 * ============================================================================
 * UTILITÁRIOS (HUD, FEEDBACK, EMBARALHAMENTO E CONFETES)
 * ============================================================================
 */
function atualizarHUD() {
  document.getElementById("hud-tentativas").textContent = estado.tentativas;
  document.getElementById("hud-pontos").textContent = estado.pontos;
}

function exibirFeedback(texto, tipo) {
  const el = document.getElementById("feedback-msg");
  el.textContent = texto;
  el.className = `feedback ${tipo}`;
}

function embaralharArray(lista) {
  const copia = [...lista];
  for (let i = copia.length - 1; i > 0; i--) {
    const j = Math.floor(Math.random() * (i + 1));
    [copia[i], copia[j]] = [copia[j], copia[i]];
  }
  return copia;
}

function lancarConfetes() {
  const cores = ["#ef4444", "#22c55e", "#3b82f6", "#eab308", "#a855f7"];
  for (let i = 0; i < 60; i++) {
    const confete = document.createElement("div");
    confete.className = "confete";
    confete.style.left = `${Math.random() * 100}vw`;
    confete.style.backgroundColor = cores[i % cores.length];
    confete.style.animationDelay = `${Math.random() * 1.2}s`;
    document.body.appendChild(confete);
    setTimeout(() => confete.remove(), 4000);
  }
}

