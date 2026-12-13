/* =========================================================
   로희랑 아빠의 멀티 데스크펫 🐾  — app.js
   ========================================================= */
(() => {
  'use strict';

  /* ---------------------------------------------------------
     펫 데이터
     --------------------------------------------------------- */
  const PETS = [
    {
      id: 'dino', name: '띠노', kind: '민트 공룡', speed: 92, napChance: .16,
      lines: {
        idle: ['띠노는 오늘도 씩씩해! 💪', '로희야, 같이 놀자아~', '으라차차! 뭐 도와줄까?', '띠노 꼬리 살랑살랑~', '띠노는 공룡이라 힘이 세!'],
        pet: ['히히, 간지러워!', '또 쓰다듬어 줘~', '띠노 기분 최고!', '로희 손이 제일 좋아 💚'],
        snack: ['냠냠! 맛있다아~', '간식은 언제나 환영!', '우물우물… 더 있어?'],
        ball: ['공이다! 내가 잡을래!', '톡! 잡았다~', '한 번 더 던져줘!'],
        cheer: ['우와, 해냈어! 짝짝짝 👏', '로희 최고! 띠노가 응원해!', '굿굿! 띠노도 신났어!'],
        sleep: ['쿨쿨… 꿈에서도 놀자~', '새근새근… 띠노 자는 중 💤']
      }
    },
    {
      id: 'cat', name: '별이', kind: '우주 고양이', speed: 74, napChance: .24,
      lines: {
        idle: ['야옹~ 별에서 왔어요 🚀', '우주는 엄청 넓대~', '별이랑 같이 별 보러 갈래?', '야옹야옹, 심심해~', '별이는 은하수를 산책해'],
        pet: ['야옹~ 기분 좋아', '골골골…', '별이 쓰다듬 받는 중 ✨'],
        snack: ['냠… 우주 간식 최고!', '야옹! 하나 더!', '맛있다냥~'],
        ball: ['별똥별처럼 달려갈게!', '톡! 잡았다냥~', '공이 우주선처럼 빨라!'],
        cheer: ['야옹! 대단해!', '별이도 신나서 두 바퀴 돌았어!', '짝짝! 별이의 박수!'],
        sleep: ['쿨… 꿈나라 여행 중 💤', '야옹… 별에서 자는 중']
      }
    },
    {
      id: 'redpanda', name: '포포', kind: '레서판다', speed: 86, napChance: .18,
      lines: {
        idle: ['포포 가방에 간식 있어! 🎒', '오늘은 뭐 하고 놀까?', '포포는 궁금한 게 많아!', '어깨동무 좋아~', '포포 책가방 메고 학교 갈래?'],
        pet: ['히히, 포포 간지러!', '가방은 안 열어도 돼~', '포포 마음이 몽글몽글'],
        snack: ['우와! 포포가 제일 좋아하는 거야!', '냠냠, 고마워~', '가방에 넣어 둘까?'],
        ball: ['달려간다! 폴짝폴짝!', '포포 손에 딱!', '공이 통통 튀어!'],
        cheer: ['포포도 같이 기뻐! 만세!', '짝짝짝! 포포가 박수 쳐!', '해냈다! 최고야!'],
        sleep: ['새근새근… 꿈에서도 간식~', '포포는 낮잠이 좋아 💤']
      }
    },
    {
      id: 'bunny', name: '몽이&삐약', kind: '토끼와 병아리', speed: 100, napChance: .2,
      lines: {
        idle: ['삐약! 몽이는 포근해 🐰', '쪼옥~ 안아줄래?', '삐약삐약! 같이 놀자!', '몽이 귀가 쫑긋!', '삐약이는 노래를 불러~'],
        pet: ['몽글몽글~ 기분 좋아', '삐약! 나도 쓰다듬어 줘!', '폭신폭신하지?'],
        snack: ['삐약! 냠냠!', '몽이도 삐약이도 배불러~', '고소한 냄새!'],
        ball: ['폴짝! 잡았다!', '삐약! 공이 통통!', '몽이가 제일 빨라!'],
        cheer: ['만세! 삐약삐약!', '몽이랑 삐약이 같이 축하해!', '삐약! 짝짝짝!'],
        sleep: ['새근새근… 몽이 자는 중 💤', '삐약… 꿈나라 가자']
      }
    }
  ];

  const THEME_COLOR = { room: '#ffe6d5', meadow: '#cfeeff', night: '#101838' };
  const AFF_LEVELS = [
    [0, '새싹 친구'], [20, '좋은 친구'], [45, '단짝 친구'],
    [70, '베스트 프렌드'], [92, '영원한 단짝']
  ];

  /* ---------------------------------------------------------
     작은 도구들
     --------------------------------------------------------- */
  const $ = (sel, root = document) => root.querySelector(sel);
  const $$ = (sel, root = document) => Array.from(root.querySelectorAll(sel));
  const pick = (arr) => arr[Math.floor(Math.random() * arr.length)];
  const rnd = (a, b) => a + Math.random() * (b - a);
  const clamp = (v, a, b) => Math.min(b, Math.max(a, v));
  const esc = (s) => String(s).replace(/[&<>"']/g, (c) => ({ '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' }[c]));

  const store = {
    get(k, d) {
      try { const v = localStorage.getItem('deskpet.v1.' + k); return v === null ? d : JSON.parse(v); }
      catch (e) { return d; }
    },
    set(k, v) {
      try { localStorage.setItem('deskpet.v1.' + k, JSON.stringify(v)); } catch (e) { /* 무시 */ }
    }
  };

  /* ---------------------------------------------------------
     소리 (Web Audio)
     --------------------------------------------------------- */
  const Sound = {
    ctx: null,
    muted: store.get('muted', false),
    ensure() {
      if (this.muted) return null;
      if (!this.ctx) {
        const AC = window.AudioContext || window.webkitAudioContext;
        if (!AC) return null;
        try { this.ctx = new AC(); } catch (e) { return null; }
      }
      if (this.ctx.state === 'suspended') this.ctx.resume();
      return this.ctx;
    },
    tone(f, dur, opt = {}) {
      const ctx = this.ensure();
      if (!ctx) return;
      const t0 = ctx.currentTime + (opt.delay || 0);
      const osc = ctx.createOscillator();
      const g = ctx.createGain();
      osc.type = opt.type || 'sine';
      osc.frequency.setValueAtTime(f, t0);
      if (opt.f2) osc.frequency.exponentialRampToValueAtTime(Math.max(40, opt.f2), t0 + dur);
      const vol = opt.vol == null ? .1 : opt.vol;
      g.gain.setValueAtTime(.0001, t0);
      g.gain.exponentialRampToValueAtTime(vol, t0 + Math.min(.02, dur / 3));
      g.gain.exponentialRampToValueAtTime(.0001, t0 + dur);
      osc.connect(g).connect(ctx.destination);
      osc.start(t0);
      osc.stop(t0 + dur + .04);
    },
    pet() { this.tone(720, .09, { type: 'triangle', vol: .09 }); this.tone(1046, .12, { type: 'triangle', vol: .08, delay: .07 }); },
    snack() { this.tone(420, .07, { type: 'square', vol: .05, f2: 780 }); this.tone(300, .09, { type: 'triangle', vol: .07, delay: .08, f2: 200 }); },
    ball() { this.tone(180, .18, { type: 'sine', vol: .11, f2: 520 }); },
    catchBall() { this.tone(300, .12, { type: 'triangle', vol: .09, f2: 620 }); this.tone(880, .1, { type: 'triangle', vol: .06, delay: .08 }); },
    cheer() { [523, 659, 784, 1046].forEach((f, i) => this.tone(f, .16, { type: 'triangle', vol: .075, delay: i * .085 })); },
    done() { [784, 988, 1318].forEach((f, i) => this.tone(f, .3, { type: 'sine', vol: .1, delay: i * .18 })); },
    tap() { this.tone(560, .06, { type: 'sine', vol: .05 }); }
  };

  /* ---------------------------------------------------------
     상태
     --------------------------------------------------------- */
  const state = {
    pet: store.get('pet', 'dino'),
    theme: store.get('theme', 'room'),
    affection: clamp(store.get('affection', 10), 0, 100),
    todos: store.get('todos', []),
    phrases: store.get('phrases', [])
  };
  if (!PETS.some((p) => p.id === state.pet)) state.pet = 'dino';
  if (!THEME_COLOR[state.theme]) state.theme = 'room';

  const app = $('#app');
  const stage = $('#stage');
  const petEl = $('#pet');
  const petImg = $('#petImg');
  const petWrap = $('.peta-wrap');
  const bubble = $('#bubble');
  const bubbleText = $('#bubbleText');
  const fxEl = $('#fx');
  const stageItems = $('#stageItems');
  const petNameTip = $('#petNameTip');
  const toastEl = $('#toast');

  /* ---------------------------------------------------------
     펫 엔진
     --------------------------------------------------------- */
  const engine = {
    x: 0,
    target: 0,
    facing: 1,
    mode: 'idle',
    pose: 'idle',
    token: 0,
    lastT: 0,
    renderedX: null,
    renderedFacing: null,
    renderedLift: null,
    lift: 0,
    dragging: false,
    lastInteract: Date.now(),
    fetching: null,   // 'snack' | 'ball'
    itemEl: null
  };

  const petSize = () => petEl.getBoundingClientRect().width || 240;
  const walkRange = () => Math.max(0, stage.clientWidth - petSize());

  function placePet(px) {
    engine.x = clamp(px, 0, walkRange());
    render();
  }

  function render(force) {
    if (force || engine.renderedX !== engine.x) {
      petEl.style.transform = `translate3d(${engine.x.toFixed(2)}px,0,0)`;
      engine.renderedX = engine.x;
    }
    if (force || engine.renderedFacing !== engine.facing || engine.renderedLift !== engine.lift) {
      const flip = engine.facing < 0 ? 'scaleX(-1)' : 'scaleX(1)';
      petWrap.style.transform = `translateY(${engine.lift.toFixed(1)}px) ${flip}`;
      engine.renderedFacing = engine.facing;
      engine.renderedLift = engine.lift;
    }
  }

  function currentPet() { return PETS.find((p) => p.id === state.pet) || PETS[0]; }

  function applyPose() {
    const p = currentPet();
    let pose = 'idle';
    if (engine.mode === 'happy') pose = 'jump';
    else if (engine.mode === 'drag') pose = 'drag';
    else if (engine.mode === 'eat') pose = 'eat';
    else if (engine.mode === 'sleep') pose = 'sleep';
    else if (engine.mode === 'rest') pose = 'rest';
    if (pose !== engine.pose) {
      engine.pose = pose;
      petImg.src = `assets/pets/${p.id}-${pose}.png`;
    }
    petEl.classList.toggle('walking', engine.mode === 'walk' || engine.mode === 'fetch');
    petEl.classList.toggle('happy', engine.mode === 'happy');
    petEl.classList.toggle('eating', engine.mode === 'eat');
    petEl.classList.toggle('dragging', engine.mode === 'drag');
    petEl.classList.toggle('sleeping', engine.mode === 'rest' || engine.mode === 'sleep');
  }

  function setMode(mode, dur) {
    engine.mode = mode;
    const my = ++engine.token;
    applyPose();
    if (dur) {
      setTimeout(() => {
        if (my === engine.token && engine.mode === mode) setMode('idle');
      }, dur);
    }
  }

  function walkTo(px, then) {
    engine.target = clamp(px, 0, walkRange());
    engine.afterWalk = then || null;
    engine.facing = engine.target >= engine.x ? 1 : -1;
    setMode('walk');
  }

  function arrive() {
    const cb = engine.afterWalk;
    engine.afterWalk = null;
    if (engine.mode === 'fetch') { eatIt(); return; }
    setMode('idle');
    if (cb) cb();
  }

  /* ---- 행동 스케줄러 ---- */
  let thinkTimer = 0;
  let chatTimer = 0;

  function scheduleThink(ms) {
    clearTimeout(thinkTimer);
    thinkTimer = setTimeout(behave, ms);
  }

  function busy() {
    return engine.mode === 'fetch' || engine.mode === 'eat' || engine.mode === 'happy';
  }

  function behave() {
    if (engine.dragging) { scheduleThink(700); return; }
    if (busy()) { scheduleThink(1600); return; }
    const p = currentPet();
    // 한참 가만히 두면 옆으로 누워 쿨쿨
    if (Date.now() - engine.lastInteract > 42000 && engine.mode !== 'sleep') {
      setMode('sleep', rnd(9000, 16000));
      scheduleThink(rnd(10000, 17000));
      return;
    }
    const r = Math.random();
    if (r < .58) {
      const target = Math.random() < .5
        ? clamp(engine.x + rnd(-160, 160), 0, walkRange())
        : rnd(0, walkRange());
      walkTo(target, () => scheduleThink(rnd(700, 2400)));
    } else if (r < .58 + p.napChance) {
      setMode('rest', rnd(4200, 8000));
      scheduleThink(rnd(4600, 8400));
    } else if (r < .9) {
      setMode('idle');
      speak(pick(p.lines.idle), 3000);
      scheduleThink(rnd(2600, 5200));
    } else {
      setMode('idle');
      scheduleThink(rnd(1400, 2600));
    }
  }

  function chat() {
    if (!engine.dragging && !busy() && engine.mode !== 'rest' && engine.mode !== 'sleep' && !bubble.classList.contains('show')) {
      speak(pickTalk(), 2800);
    }
    chatTimer = setTimeout(chat, rnd(22000, 38000));
  }

  /* ---- 말풍선 ---- */
  let bubbleTimer = 0;
  function speak(text, ms = 3000) {
    if (!text) return;
    bubbleText.textContent = text;
    bubble.classList.add('show');
    // 화면 밖으로 넘치지 않게 살짝 밀어 줌
    requestAnimationFrame(() => {
      const b = bubble.getBoundingClientRect();
      const s = stage.getBoundingClientRect();
      let dx = 0;
      if (b.left < 10) dx = 10 - b.left;
      else if (b.right > s.right - 10) dx = (s.right - 10) - b.right;
      bubble.style.setProperty('--bd', dx.toFixed(1) + 'px');
    });
    clearTimeout(bubbleTimer);
    bubbleTimer = setTimeout(() => {
      bubble.classList.remove('show');
      bubble.style.setProperty('--bd', '0px');
    }, ms);
  }

  function pickTalk() {
    const p = currentPet();
    if (state.phrases.length && Math.random() < .38) return pick(state.phrases);
    return pick(p.lines.idle);
  }

  /* ---- 하트 / 색종이 ---- */
  function hearts(n = 6, big = false) {
    const rect = petEl.getBoundingClientRect();
    const stageRect = stage.getBoundingClientRect();
    for (let i = 0; i < n; i++) {
      const el = document.createElement('span');
      el.className = 'heart-fx';
      el.textContent = big ? '💖' : pick(['💗', '💖', '💕', '✨', '💘']);
      el.style.left = (rect.left - stageRect.left + rect.width / 2 + rnd(-26, 26)) + 'px';
      el.style.top = (rect.top - stageRect.top + rect.height * .28 + rnd(-14, 14)) + 'px';
      el.style.setProperty('--dx', rnd(-28, 28).toFixed(0) + 'px');
      el.style.fontSize = rnd(14, 24).toFixed(0) + 'px';
      el.style.animationDelay = (i * 45) + 'ms';
      stageItems.appendChild(el);
      setTimeout(() => el.remove(), 1400 + i * 45);
    }
  }

  function confetti(n = 16) {
    const palette = ['#ff9ec4', '#ffd36e', '#8fe0b0', '#8fd4ff', '#c3b6ff', '#ffb59c'];
    const rect = petEl.getBoundingClientRect();
    const stageRect = stage.getBoundingClientRect();
    for (let i = 0; i < n; i++) {
      const el = document.createElement('span');
      el.className = 'confetti';
      el.style.background = pick(palette);
      el.style.left = (rect.left - stageRect.left + rect.width / 2 + rnd(-30, 30)) + 'px';
      el.style.top = (rect.top - stageRect.top + rect.height * .2) + 'px';
      el.style.setProperty('--dx', rnd(-40, 40).toFixed(0) + 'px');
      el.style.animationDelay = (i * 30) + 'ms';
      stageItems.appendChild(el);
      setTimeout(() => el.remove(), 1900);
    }
  }

  /* ---- 친밀도 ---- */
  function affLabel(v) {
    let label = AFF_LEVELS[0][1];
    for (const [min, name] of AFF_LEVELS) if (v >= min) label = name;
    return label;
  }
  function renderAffection(pop) {
    const fill = $('#affFill');
    const label = $('#affLabel');
    fill.style.width = Math.max(4, state.affection) + '%';
    label.textContent = affLabel(state.affection);
    $('#affection').setAttribute('title', `친밀도 ${state.affection}% · ${affLabel(state.affection)}`);
    if (pop) {
      const a = $('#affection');
      a.classList.add('pop');
      setTimeout(() => a.classList.remove('pop'), 320);
    }
  }
  function addAffection(n) {
    const before = state.affection;
    state.affection = clamp(state.affection + n, 0, 100);
    store.set('affection', state.affection);
    renderAffection(true);
    if (before < 100 && state.affection >= 100) {
      setTimeout(() => {
        speak('우리 이제 영원한 단짝이야! 💞', 3500);
        confetti(22); Sound.cheer();
      }, 700);
    }
  }

  /* ---- 상호작용 ---- */
  function petThePet() {
    const p = currentPet();
    engine.lastInteract = Date.now();
    Sound.pet();
    setMode('happy', 1800);
    hearts(7);
    addAffection(2);
    speak(pick(p.lines.pet), 2400);
    scheduleThink(rnd(2200, 3400));
  }

  function spawnSnack(px) {
    const el = document.createElement('div');
    el.className = 'snack-item';
    el.textContent = pick(['🍪', '🍓', '🥕', '🍬', '🍎']);
    el.style.left = (px + petSize() / 2 - 16) + 'px';
    el.style.bottom = 'calc(var(--ground) + 2px)';
    stageItems.appendChild(el);
    return el;
  }

  function giveSnack() {
    if (busy()) { toast('펫이 지금 놀고 있어요 :)'); return; }
    engine.lastInteract = Date.now();
    const px = clamp(rnd(petSize() * .2, walkRange()), 0, walkRange());
    const el = spawnSnack(px);
    engine.itemEl = el;
    engine.fetching = 'snack';
    Sound.tap();
    setTimeout(() => {
      engine.target = clamp(px, 0, walkRange());
      engine.facing = engine.target >= engine.x ? 1 : -1;
      setMode('fetch');
    }, 640);
    // 간식이 너무 멀면 먼저 걸어가기
    scheduleThink(99999);
  }

  function throwBall() {
    if (busy()) { toast('펫이 지금 놀고 있어요 :)'); return; }
    engine.lastInteract = Date.now();
    const startX = clamp(engine.x + petSize() * .5 - 17, 0, stage.clientWidth - 34);
    const target = clamp(rnd(0, walkRange()), 0, walkRange());
    const el = document.createElement('div');
    el.className = 'ball-item';
    el.style.left = startX + 'px';
    el.style.bottom = 'calc(var(--ground) + 8px)';
    el.style.transition = 'left .62s cubic-bezier(.25,.8,.35,1)';
    stageItems.appendChild(el);
    Sound.ball();
    engine.itemEl = el;
    engine.fetching = 'ball';
    requestAnimationFrame(() => requestAnimationFrame(() => { el.style.left = (target + petSize() / 2 - 17) + 'px'; }));
    scheduleThink(99999);
    setTimeout(() => {
      engine.target = clamp(target, 0, walkRange());
      engine.facing = engine.target >= engine.x ? 1 : -1;
      setMode('fetch');
    }, 660);
  }

  function eatIt() {
    const p = currentPet();
    const kind = engine.fetching;
    engine.fetching = null;
    if (engine.itemEl && engine.itemEl.parentNode) engine.itemEl.remove();
    engine.itemEl = null;
    engine.lastInteract = Date.now();
    setMode('eat', 2800);
    if (kind === 'ball') { Sound.catchBall(); hearts(4); addAffection(4); speak(pick(p.lines.ball), 2400); }
    else { Sound.snack(); hearts(5); addAffection(6); speak(pick(p.lines.snack), 2400); }
    scheduleThink(2400);
  }

  function celebrateCheer() {
    const p = currentPet();
    Sound.cheer();
    setMode('happy', 1600);
    hearts(9);
    confetti(14);
    addAffection(3);
    speak(pick(p.lines.cheer), 3000);
    scheduleThink(3200);
  }

  /* ---- 메인 루프 ---- */
  function loop(t) {
    const dt = engine.lastT ? Math.min(60, t - engine.lastT) / 1000 : 0;
    engine.lastT = t;
    if ((engine.mode === 'walk' || engine.mode === 'fetch') && dt) {
      const sp = currentPet().speed;
      const dir = Math.sign(engine.target - engine.x);
      if (dir !== 0) {
        engine.facing = dir;
        engine.x += dir * sp * dt;
        if ((dir > 0 && engine.x >= engine.target) || (dir < 0 && engine.x <= engine.target)) {
          engine.x = engine.target;
          render();
          arrive();
          requestAnimationFrame(loop);
          return;
        }
      } else {
        arrive();
      }
    }
    render();
    requestAnimationFrame(loop);
  }

  /* ---------------------------------------------------------
     펫 전환
     --------------------------------------------------------- */
  function buildPetBar() {
    const bar = $('#petbar');
    bar.innerHTML = PETS.map((p) => `
      <button class="pchip" data-pet="${p.id}" type="button" role="tab" aria-selected="false" title="${esc(p.name)} · ${esc(p.kind)}">
        <img src="assets/pets/${p.id}-idle.png" alt="${esc(p.name)}" />
        <span>${esc(p.name)}</span>
      </button>`).join('');
    bar.addEventListener('click', (e) => {
      const btn = e.target.closest('.pchip');
      if (btn) switchPet(btn.dataset.pet);
    });
  }

  function switchPet(id) {
    const p = PETS.find((x) => x.id === id);
    if (!p || id === state.pet) return;
    state.pet = id;
    store.set('pet', id);
    engine.pose = '';
    applyPose();
    petImg.alt = p.name;
    petNameTip.textContent = p.name;
    $$('.pchip').forEach((c) => {
      const on = c.dataset.pet === id;
      c.classList.toggle('active', on);
      c.setAttribute('aria-selected', on ? 'true' : 'false');
    });
    Sound.tap();
    setMode('idle');
    speak(`${p.name} 등장! ${pick(p.lines.idle)}`, 2800);
    hearts(3);
    scheduleThink(rnd(1400, 2600));
  }

  function initPet() {
    const p = currentPet();
    petImg.src = `assets/pets/${p.id}-idle.png`;
    petImg.alt = p.name;
    petNameTip.textContent = p.name;
    $$('.pchip').forEach((c) => {
      const on = c.dataset.pet === state.pet;
      c.classList.toggle('active', on);
      c.setAttribute('aria-selected', on ? 'true' : 'false');
    });
    requestAnimationFrame(() => {
      placePet(walkRange() * .5);
      scheduleThink(rnd(900, 1800));
      chatTimer = setTimeout(chat, rnd(12000, 20000));
      requestAnimationFrame(loop);
    });
  }

  /* ---------------------------------------------------------
     테마
     --------------------------------------------------------- */
  function setTheme(name, announce = true) {
    if (!THEME_COLOR[name]) name = 'room';
    state.theme = name;
    store.set('theme', name);
    app.dataset.theme = name;
    const meta = document.querySelector('meta[name="theme-color"]');
    if (meta) meta.setAttribute('content', THEME_COLOR[name]);
    $$('.theme-opt').forEach((b) => b.classList.toggle('active', b.dataset.theme === name));
    if (announce) {
      const label = { room: '포근한 내 방으로', meadow: '초원 놀이터로', night: '별빛 밤하늘로' }[name];
      toast(`${label} 바뀌었어요`);
      Sound.tap();
    }
  }

  function buildNight() {
    const stars = $('#ntStars');
    const frag = document.createDocumentFragment();
    for (let i = 0; i < 70; i++) {
      const s = document.createElement('i');
      const sz = rnd(1.4, 3.4);
      s.style.left = rnd(0, 100).toFixed(2) + '%';
      s.style.top = rnd(0, 78).toFixed(2) + '%';
      s.style.width = s.style.height = sz.toFixed(1) + 'px';
      s.style.animationDelay = rnd(0, 4).toFixed(2) + 's';
      s.style.animationDuration = rnd(2.6, 5.4).toFixed(2) + 's';
      s.style.opacity = rnd(.35, 1).toFixed(2);
      frag.appendChild(s);
    }
    stars.appendChild(frag);

    const flies = $('#ntFlies');
    for (let i = 0; i < 12; i++) {
      const f = document.createElement('i');
      f.style.left = rnd(2, 96).toFixed(1) + '%';
      f.style.top = rnd(52, 92).toFixed(1) + '%';
      f.style.animationDelay = rnd(0, 6).toFixed(2) + 's';
      f.style.animationDuration = rnd(7, 13).toFixed(1) + 's';
      flies.appendChild(f);
    }
  }

  /* ---------------------------------------------------------
     서랍 & 탭
     --------------------------------------------------------- */
  let drawerTab = 'todo';
  function openDrawer(tab) {
    if (tab) drawerTab = tab;
    $$('.dtab').forEach((b) => {
      const on = b.dataset.tab === drawerTab;
      b.classList.toggle('active', on);
      b.setAttribute('aria-selected', on ? 'true' : 'false');
    });
    $$('.panel').forEach((p) => p.classList.toggle('active', p.id === 'panel-' + drawerTab));
    $$('.tab').forEach((b) => b.classList.toggle('active', b.dataset.tab === drawerTab));
    $('#drawer').classList.add('open');
    $('#drawer').setAttribute('aria-hidden', 'false');
    app.classList.add('drawer-open');
  }
  function closeDrawer() {
    $('#drawer').classList.remove('open');
    $('#drawer').setAttribute('aria-hidden', 'true');
    app.classList.remove('drawer-open');
    $$('.tab').forEach((b) => b.classList.remove('active'));
  }
  function toggleDrawer(tab) {
    const open = $('#drawer').classList.contains('open');
    if (open && drawerTab === tab) closeDrawer();
    else openDrawer(tab);
    Sound.tap();
  }

  /* ---------------------------------------------------------
     할 일
     --------------------------------------------------------- */
  function renderTodos() {
    const list = $('#todoList');
    const empty = $('#todoEmpty');
    const total = state.todos.length;
    const done = state.todos.filter((t) => t.done).length;
    $('#todoCount').textContent = `${done} / ${total}`;
    $('#todoFill').style.width = total ? (done / total * 100) + '%' : '0%';
    empty.style.display = total ? 'none' : 'block';
    list.innerHTML = state.todos.map((t) => `
      <li class="todo-item ${t.done ? 'done' : ''}" data-id="${t.id}">
        <button class="tcheck" type="button" aria-label="${t.done ? '완료 취소' : '완료'}" aria-pressed="${t.done}">✓</button>
        <span class="ttext">${esc(t.text)}</span>
        <button class="del-btn" type="button" aria-label="삭제">✕</button>
      </li>`).join('');
  }

  function addTodo(text) {
    text = text.trim();
    if (!text) return;
    state.todos.push({ id: Date.now().toString(36) + Math.random().toString(36).slice(2, 5), text, done: false });
    store.set('todos', state.todos);
    renderTodos();
    Sound.tap();
  }

  function bindTodos() {
    $('#todoForm').addEventListener('submit', (e) => {
      e.preventDefault();
      const input = $('#todoInput');
      addTodo(input.value);
      input.value = '';
      input.focus();
    });
    $('#todoList').addEventListener('click', (e) => {
      const item = e.target.closest('.todo-item');
      if (!item) return;
      const id = item.dataset.id;
      const todo = state.todos.find((t) => t.id === id);
      if (!todo) return;
      if (e.target.closest('.del-btn')) {
        state.todos = state.todos.filter((t) => t.id !== id);
        store.set('todos', state.todos);
        renderTodos();
        Sound.tap();
        return;
      }
      if (e.target.closest('.tcheck')) {
        todo.done = !todo.done;
        store.set('todos', state.todos);
        renderTodos();
        if (todo.done) {
          celebrateCheer();
          setTimeout(() => speak(`"${todo.text}" 끝! 로희야 최고야! 🎉`, 3200), 300);
        } else {
          Sound.tap();
        }
      }
    });
  }

  /* ---------------------------------------------------------
     타이머
     --------------------------------------------------------- */
  const timer = {
    total: 180, remain: 180, running: false, endAt: 0, id: 0,
    presetName: '양치 3분'
  };
  const RING_C = 2 * Math.PI * 52;

  function fmt(sec) {
    sec = Math.max(0, Math.ceil(sec));
    const m = Math.floor(sec / 60);
    const s = sec % 60;
    return String(m).padStart(2, '0') + ':' + String(s).padStart(2, '0');
  }

  function renderTimer() {
    $('#timerTime').textContent = fmt(timer.remain);
    $('#timerName').textContent = timer.presetName;
    const ratio = timer.total ? timer.remain / timer.total : 0;
    $('#ringFg').style.strokeDashoffset = (RING_C * (1 - ratio)).toFixed(1);
    $('#timerStart').textContent = timer.running ? '일시정지' : (timer.remain < timer.total && timer.remain > 0 ? '계속' : '시작');
    $('.timer-wrap').classList.toggle('running', timer.running);
  }

  function tickTimer() {
    if (!timer.running) return;
    timer.remain = Math.max(0, (timer.endAt - Date.now()) / 1000);
    renderTimer();
    if (timer.remain <= 0) finishTimer();
  }

  function startTimer() {
    if (timer.running) {
      timer.running = false;
      clearInterval(timer.id);
      renderTimer();
      Sound.tap();
      return;
    }
    if (timer.remain <= 0.05) timer.remain = timer.total;
    timer.running = true;
    timer.endAt = Date.now() + timer.remain * 1000;
    clearInterval(timer.id);
    timer.id = setInterval(tickTimer, 200);
    renderTimer();
    Sound.tap();
  }

  function resetTimer() {
    timer.running = false;
    clearInterval(timer.id);
    timer.remain = timer.total;
    renderTimer();
    Sound.tap();
  }

  function finishTimer() {
    timer.running = false;
    clearInterval(timer.id);
    timer.remain = 0;
    renderTimer();
    Sound.done();
    setTimeout(() => Sound.done(), 900);
    toast(`⏰ ${timer.presetName} 끝!`);
    setMode('happy', 2600);
    hearts(10, true);
    confetti(18);
    addAffection(4);
    speak(`${timer.presetName} 끝났어! 로희 대단해! 🎉`, 4000);
    scheduleThink(3600);
  }

  function bindTimer() {
    $('#timerPresets').addEventListener('click', (e) => {
      const b = e.target.closest('.preset');
      if (!b) return;
      $$('.preset').forEach((p) => p.classList.remove('active'));
      b.classList.add('active');
      timer.total = Number(b.dataset.sec);
      timer.remain = timer.total;
      timer.presetName = b.textContent.replace(/^[^\s]+\s/, '');
      timer.running = false;
      clearInterval(timer.id);
      renderTimer();
      Sound.tap();
    });
    $('#timerStart').addEventListener('click', startTimer);
    $('#timerReset').addEventListener('click', resetTimer);
    renderTimer();
  }

  /* ---------------------------------------------------------
     대사 등록
     --------------------------------------------------------- */
  function renderTalk() {
    const list = $('#talkList');
    $('#talkEmpty').style.display = state.phrases.length ? 'none' : 'block';
    list.innerHTML = state.phrases.map((t, i) => `
      <li class="talk-item" data-i="${i}">
        <span class="q">💬</span>
        <span class="ttext">${esc(t)}</span>
        <button class="del-btn" type="button" aria-label="삭제">✕</button>
      </li>`).join('');
  }

  function bindTalk() {
    $('#talkForm').addEventListener('submit', (e) => {
      e.preventDefault();
      const input = $('#talkInput');
      const v = input.value.trim();
      if (!v) return;
      state.phrases.push(v);
      store.set('phrases', state.phrases);
      input.value = '';
      renderTalk();
      Sound.tap();
      toast('대사를 등록했어요!');
      speak(v, 2400);
    });
    $('#talkList').addEventListener('click', (e) => {
      const btn = e.target.closest('.del-btn');
      if (!btn) return;
      const li = btn.closest('.talk-item');
      const i = Number(li.dataset.i);
      state.phrases.splice(i, 1);
      store.set('phrases', state.phrases);
      renderTalk();
      Sound.tap();
    });
  }

  /* ---------------------------------------------------------
     토스트 / 테마 시트 / 설치
     --------------------------------------------------------- */
  let toastTimer = 0;
  function toast(msg, ms = 2200) {
    toastEl.textContent = msg;
    toastEl.classList.add('show');
    clearTimeout(toastTimer);
    toastTimer = setTimeout(() => toastEl.classList.remove('show'), ms);
  }

  let installEvent = null;
  function bindThemeSheet() {
    const sheet = $('#themeSheet');
    $('#themeBtn').addEventListener('click', () => {
      const open = sheet.classList.toggle('open');
      sheet.setAttribute('aria-hidden', open ? 'false' : 'true');
      $('#themeBtn').setAttribute('aria-expanded', open ? 'true' : 'false');
      Sound.tap();
    });
    sheet.addEventListener('click', (e) => {
      if (e.target === sheet) {
        sheet.classList.remove('open');
        sheet.setAttribute('aria-hidden', 'true');
      }
    });
    $('#themeOptions').addEventListener('click', (e) => {
      const b = e.target.closest('.theme-opt');
      if (!b) return;
      setTheme(b.dataset.theme);
      setTimeout(() => {
        sheet.classList.remove('open');
        sheet.setAttribute('aria-hidden', 'true');
      }, 220);
    });

    const installBtn = $('#installBtn');
    if (installBtn) {
      const standalone = window.matchMedia('(display-mode: standalone)').matches || window.navigator.standalone;
      const isIOS = /iphone|ipad|ipod/i.test(navigator.userAgent);
      if (standalone) installBtn.style.display = 'none';
      else if (isIOS) {
        installBtn.style.display = 'flex';
        installBtn.textContent = '📲 아이폰: 공유 → 홈 화면에 추가';
      }
      window.addEventListener('beforeinstallprompt', (e) => {
        e.preventDefault();
        installEvent = e;
        installBtn.style.display = 'flex';
        installBtn.textContent = '📲 홈 화면에 추가';
      });
      installBtn.addEventListener('click', async () => {
        if (!installEvent) { toast('브라우저 메뉴의 “홈 화면에 추가”를 눌러 주세요'); return; }
        installEvent.prompt();
        try { await installEvent.userChoice; } catch (e) { /* 무시 */ }
        installEvent = null;
        installBtn.style.display = 'none';
      });
    }
  }

  /* ---------------------------------------------------------
     소리 토글
     --------------------------------------------------------- */
  function bindSound() {
    const btn = $('#soundBtn');
    btn.setAttribute('aria-pressed', Sound.muted ? 'false' : 'true');
    btn.addEventListener('click', () => {
      Sound.muted = !Sound.muted;
      store.set('muted', Sound.muted);
      btn.setAttribute('aria-pressed', Sound.muted ? 'false' : 'true');
      if (!Sound.muted) Sound.tap();
      toast(Sound.muted ? '소리를 껐어요' : '소리를 켰어요');
    });
  }

  /* ---------------------------------------------------------
     연결
     --------------------------------------------------------- */
  function bindStage() {
    let lastDragEnd = 0;
    let dragCtx = null;

    petEl.addEventListener('click', (e) => {
      e.preventDefault();
      if (Date.now() - lastDragEnd < 320) return;
      petThePet();
    });

    /* ---- 손가락으로 집어서 끌기 (drag 포즈) ---- */
    petEl.addEventListener('pointerdown', (e) => {
      if (e.button && e.button !== 0) return;
      dragCtx = { id: e.pointerId, x0: e.clientX, y0: e.clientY, startX: engine.x, moved: false };
      try { petEl.setPointerCapture(e.pointerId); } catch (err) { /* 무시 */ }
    });

    petEl.addEventListener('pointermove', (e) => {
      if (!dragCtx || dragCtx.id !== e.pointerId) return;
      const dx = e.clientX - dragCtx.x0;
      const dy = e.clientY - dragCtx.y0;
      if (!dragCtx.moved && Math.hypot(dx, dy) > 6) {
        dragCtx.moved = true;
        engine.dragging = true;
        engine.lastInteract = Date.now();
        clearTimeout(thinkTimer);
        setMode('drag');
      }
      if (dragCtx.moved) {
        e.preventDefault();
        placePet(dragCtx.startX + dx);
        engine.lift = clamp(dy * 0.55, -90, 34);
        render();
      }
    });

    const endDrag = (e) => {
      if (!dragCtx) return;
      const moved = dragCtx.moved;
      dragCtx = null;
      if (!moved) return;
      engine.dragging = false;
      engine.lift = 0;
      lastDragEnd = Date.now();
      setMode('idle');
      render(true);
      Sound.tap();
      hearts(3);
      speak(pick(['어이쿠~ 착륙!', '나 잡아 봐라~', '높이 올라갔네!', '살짝 매달렸어~']), 2200);
      scheduleThink(rnd(1000, 2000));
    };
    petEl.addEventListener('pointerup', endDrag);
    petEl.addEventListener('pointercancel', endDrag);
    petEl.addEventListener('keydown', (e) => {
      if (e.key === 'Enter' || e.key === ' ') { e.preventDefault(); petThePet(); }
    });
    $('#snackBtn').addEventListener('click', giveSnack);
    $('#ballBtn').addEventListener('click', throwBall);
    $('#hintBtn').addEventListener('click', () => {
      toast('펫을 콕 눌러 보세요! 쓰다듬으면 하트가 팡 🐾');
      hearts(3);
      Sound.tap();
    });

    $$('.tab').forEach((b) => {
      b.addEventListener('click', () => {
        if (b.id === 'affTab') {
          toast(`친밀도 ${state.affection}% · ${affLabel(state.affection)} 💗`);
          hearts(5);
          Sound.tap();
          return;
        }
        toggleDrawer(b.dataset.tab);
      });
    });
    $$('.dtab').forEach((b) => {
      b.addEventListener('click', () => {
        drawerTab = b.dataset.tab;
        openDrawer(drawerTab);
        Sound.tap();
      });
    });
    $('#drawerClose').addEventListener('click', closeDrawer);

    // 모바일: 서랍이 열린 상태에서 무대를 누르면 닫기
    stage.addEventListener('click', (e) => {
      if ($('#drawer').classList.contains('open') && !e.target.closest('#playbar') && !e.target.closest('#pet')) closeDrawer();
    });

    document.addEventListener('keydown', (e) => {
      if (e.key === 'Escape') {
        closeDrawer();
        $('#themeSheet').classList.remove('open');
        $('#themeSheet').setAttribute('aria-hidden', 'true');
      }
    });

    const setTopH = () => {
      const h = $('.topbar').offsetHeight;
      if (h) document.documentElement.style.setProperty('--topbar-h', h + 'px');
    };
    setTopH();

    window.addEventListener('resize', () => {
      setTopH();
      const max = walkRange();
      if (engine.x > max) placePet(max);
      render(true);
    });
  }

  /* ---------------------------------------------------------
     시작
     --------------------------------------------------------- */
  function preload() {
    const urls = [];
    PETS.forEach((p) => ['idle', 'jump', 'rest', 'sleep', 'drag', 'eat'].forEach((pose) => urls.push(`assets/pets/${p.id}-${pose}.png`)));
    let left = urls.length;
    return new Promise((resolve) => {
      const done = () => { if (--left <= 0) resolve(); };
      urls.forEach((u) => {
        const img = new Image();
        img.onload = done;
        img.onerror = done;
        img.src = u;
      });
      setTimeout(resolve, 4500);
    });
  }

  async function init() {
    buildPetBar();
    buildNight();
    bindStage();
    bindTodos();
    bindTimer();
    bindTalk();
    bindThemeSheet();
    bindSound();
    setTheme(state.theme, false);
    renderTodos();
    renderTalk();
    renderAffection(false);

    await preload();
    initPet();
    $('#boot').classList.add('hidden');

    setTimeout(() => toast('펫을 콕 눌러 쓰다듬어 보세요 🐾', 3000), 1200);
    speak(`${currentPet().name} 왔어! 같이 놀자~`, 3000);

    // 서비스 워커
    if ('serviceWorker' in navigator) {
      window.addEventListener('load', () => {
        navigator.serviceWorker.register('sw.js').catch(() => {});
      });
    }
    // 화면 복귀 시 시간 보정
    document.addEventListener('visibilitychange', () => {
      if (!document.hidden && timer.running) tickTimer();
    });
  }

  if (document.readyState === 'loading') document.addEventListener('DOMContentLoaded', init);
  else init();
})();
