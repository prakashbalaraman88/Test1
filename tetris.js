'use strict';

/* ══════════════════════════════════════════════════════════════
   Constants
══════════════════════════════════════════════════════════════ */
const COLS = 10;
const ROWS = 20;
const CELL = 30; // px per cell on the main board

const COLORS = {
  I: '#06b6d4', O: '#eab308', T: '#a855f7',
  S: '#22c55e', Z: '#ef4444', J: '#3b82f6', L: '#f97316',
};

const TETROMINOES = {
  I: { shape: [[0,0,0,0],[1,1,1,1],[0,0,0,0],[0,0,0,0]], color: 'I' },
  O: { shape: [[1,1],[1,1]], color: 'O' },
  T: { shape: [[0,1,0],[1,1,1],[0,0,0]], color: 'T' },
  S: { shape: [[0,1,1],[1,1,0],[0,0,0]], color: 'S' },
  Z: { shape: [[1,1,0],[0,1,1],[0,0,0]], color: 'Z' },
  J: { shape: [[1,0,0],[1,1,1],[0,0,0]], color: 'J' },
  L: { shape: [[0,0,1],[1,1,1],[0,0,0]], color: 'L' },
};

const PIECE_KEYS = Object.keys(TETROMINOES);

// Points per line-clear count (single, double, triple, tetris)
const LINE_POINTS = [0, 100, 300, 500, 800];

// Drop intervals per level (ms)
const LEVEL_SPEEDS = [
  800, 717, 633, 550, 467, 383, 300, 217, 133, 100,
  83, 83, 83, 67, 67, 67, 50, 50, 50, 33,
];

/* ══════════════════════════════════════════════════════════════
   Utilities
══════════════════════════════════════════════════════════════ */
function deepCopy(arr) { return arr.map(r => [...r]); }

function randomPiece() {
  const key = PIECE_KEYS[Math.floor(Math.random() * PIECE_KEYS.length)];
  const tmino = TETROMINOES[key];
  return { shape: deepCopy(tmino.shape), color: tmino.color, key };
}

function rotateCW(shape) {
  const N = shape.length;
  return shape[0].map((_, c) => shape.map((_, r) => shape[N - 1 - r][c]));
}

function rotateCCW(shape) {
  const N = shape.length;
  return shape[0].map((_, c) => shape.map((r, ri) => shape[ri][N - 1 - c]));
}

/* ══════════════════════════════════════════════════════════════
   Particle System
══════════════════════════════════════════════════════════════ */
const particleCanvas = document.getElementById('particle-canvas');
const pCtx = particleCanvas.getContext('2d');
let particles = [];

function resizeParticleCanvas() {
  particleCanvas.width  = window.innerWidth;
  particleCanvas.height = window.innerHeight;
}
resizeParticleCanvas();
window.addEventListener('resize', resizeParticleCanvas);

function spawnLineParticles(rows, boardRect) {
  rows.forEach(row => {
    const y = boardRect.top + row * CELL + CELL / 2;
    for (let c = 0; c < COLS; c++) {
      const x = boardRect.left + c * CELL + CELL / 2;
      for (let i = 0; i < 6; i++) {
        const angle = (Math.random() * Math.PI * 2);
        const speed = 1.5 + Math.random() * 4;
        const colorKeys = Object.values(COLORS);
        particles.push({
          x, y,
          vx: Math.cos(angle) * speed,
          vy: Math.sin(angle) * speed - 2,
          size: 3 + Math.random() * 5,
          alpha: 1,
          decay: .018 + Math.random() * .018,
          color: colorKeys[Math.floor(Math.random() * colorKeys.length)],
        });
      }
    }
  });
}

function updateParticles() {
  pCtx.clearRect(0, 0, particleCanvas.width, particleCanvas.height);
  particles = particles.filter(p => p.alpha > 0);
  particles.forEach(p => {
    p.x  += p.vx;
    p.y  += p.vy;
    p.vy += .12; // gravity
    p.alpha -= p.decay;
    pCtx.save();
    pCtx.globalAlpha = Math.max(0, p.alpha);
    pCtx.fillStyle = p.color;
    pCtx.shadowColor = p.color;
    pCtx.shadowBlur = 8;
    pCtx.beginPath();
    pCtx.arc(p.x, p.y, p.size, 0, Math.PI * 2);
    pCtx.fill();
    pCtx.restore();
  });
}

/* ══════════════════════════════════════════════════════════════
   Background Grid Animation
══════════════════════════════════════════════════════════════ */
const bgCanvas = document.getElementById('bg-canvas');
const bgCtx    = bgCanvas.getContext('2d');
let bgTick = 0;

function resizeBg() {
  bgCanvas.width  = window.innerWidth;
  bgCanvas.height = window.innerHeight;
}
resizeBg();
window.addEventListener('resize', resizeBg);

function drawBg() {
  const W = bgCanvas.width, H = bgCanvas.height;
  bgCtx.clearRect(0, 0, W, H);

  const SPACING = 40;
  bgTick += .008;

  for (let x = 0; x < W; x += SPACING) {
    for (let y = 0; y < H; y += SPACING) {
      const dist = Math.sqrt((x - W/2)**2 + (y - H/2)**2);
      const wave = Math.sin(dist * .02 - bgTick * 3) * .5 + .5;
      bgCtx.globalAlpha = wave * 0.25 + 0.04;
      bgCtx.fillStyle = '#7c3aed';
      bgCtx.beginPath();
      bgCtx.arc(x, y, 1.2, 0, Math.PI * 2);
      bgCtx.fill();
    }
  }
  bgCtx.globalAlpha = 1;
}

/* ══════════════════════════════════════════════════════════════
   Game State
══════════════════════════════════════════════════════════════ */
class TetrisGame {
  constructor() {
    this.canvas    = document.getElementById('game-canvas');
    this.ctx       = this.canvas.getContext('2d');
    this.nextCanvas= document.getElementById('next-canvas');
    this.nextCtx   = this.nextCanvas.getContext('2d');
    this.holdCanvas= document.getElementById('hold-canvas');
    this.holdCtx   = this.holdCanvas.getContext('2d');

    this.reset();
    this.bindKeys();
  }

  /* ── Core reset ─────────────────────────────────────────────── */
  reset() {
    this.board       = Array.from({ length: ROWS }, () => Array(COLS).fill(null));
    this.score       = 0;
    this.lines       = 0;
    this.level       = 1;
    this.highScore   = parseInt(localStorage.getItem('tetris_hs') || '0');
    this.paused      = false;
    this.gameOver    = false;
    this.clearFlash  = false;    // row-flash animation active
    this.lockDelay   = 0;        // ms spent resting on floor
    this.lockMax     = 500;
    this.holdPiece   = null;
    this.holdUsed    = false;    // reset after each lock
    this.dropTimer   = 0;
    this.lastTime    = null;
    this.animRows    = [];       // rows being flash-animated before clear
    this.flashTimer  = 0;
    this.flashDur    = 180;      // ms for flash animation

    this.bag         = [];
    this.current     = this.spawn();
    this.next        = this.spawn();

    this.updateUI();
  }

  /* ── Piece bag (7-bag randomiser) ────────────────────────────── */
  drawBag() {
    this.bag = [...PIECE_KEYS].sort(() => Math.random() - .5);
  }
  spawn() {
    if (this.bag.length === 0) this.drawBag();
    const key  = this.bag.pop();
    const tmino = TETROMINOES[key];
    return {
      shape: deepCopy(tmino.shape),
      color: tmino.color,
      key,
      x: Math.floor(COLS / 2) - Math.floor(tmino.shape[0].length / 2),
      y: -1,
    };
  }

  /* ── Collision ───────────────────────────────────────────────── */
  collides(shape, px, py) {
    for (let r = 0; r < shape.length; r++) {
      for (let c = 0; c < shape[r].length; c++) {
        if (!shape[r][c]) continue;
        const nx = px + c, ny = py + r;
        if (nx < 0 || nx >= COLS || ny >= ROWS) return true;
        if (ny >= 0 && this.board[ny][nx]) return true;
      }
    }
    return false;
  }

  /* ── Movement ────────────────────────────────────────────────── */
  move(dx) {
    const p = this.current;
    if (!this.collides(p.shape, p.x + dx, p.y)) {
      p.x += dx;
      this.lockDelay = 0;
      return true;
    }
    return false;
  }

  rotatePiece(dir = 1) {
    const p = this.current;
    const rotated = dir > 0 ? rotateCW(p.shape) : rotateCCW(p.shape);
    // Wall-kick offsets
    const kicks = [0, -1, 1, -2, 2];
    for (const kick of kicks) {
      if (!this.collides(rotated, p.x + kick, p.y)) {
        p.shape = rotated;
        p.x += kick;
        this.lockDelay = 0;
        return;
      }
    }
  }

  softDrop() {
    const p = this.current;
    if (!this.collides(p.shape, p.x, p.y + 1)) {
      p.y++;
      this.dropTimer = 0;
      this.score += 1;
      this.updateScore();
    }
  }

  hardDrop() {
    const p = this.current;
    let dropped = 0;
    while (!this.collides(p.shape, p.x, p.y + 1)) {
      p.y++;
      dropped++;
    }
    this.score += dropped * 2;
    this.updateScore();
    this.lock();
  }

  /* ── Ghost piece ─────────────────────────────────────────────── */
  ghostY() {
    const p = this.current;
    let gy = p.y;
    while (!this.collides(p.shape, p.x, gy + 1)) gy++;
    return gy;
  }

  /* ── Hold ────────────────────────────────────────────────────── */
  hold() {
    if (this.holdUsed) return;
    const p = this.current;
    const saved = { shape: deepCopy(TETROMINOES[p.key].shape), color: p.color, key: p.key };
    if (this.holdPiece) {
      this.current = {
        ...this.holdPiece,
        shape: deepCopy(this.holdPiece.shape),
        x: Math.floor(COLS/2) - Math.floor(this.holdPiece.shape[0].length / 2),
        y: -1,
      };
    } else {
      this.current = this.next;
      this.next    = this.spawn();
    }
    this.holdPiece = saved;
    this.holdUsed  = true;
    this.lockDelay = 0;
  }

  /* ── Lock piece ──────────────────────────────────────────────── */
  lock() {
    const p = this.current;
    for (let r = 0; r < p.shape.length; r++) {
      for (let c = 0; c < p.shape[r].length; c++) {
        if (!p.shape[r][c]) continue;
        const ny = p.y + r;
        if (ny < 0) { this.triggerGameOver(); return; }
        this.board[ny][p.x + c] = p.color;
      }
    }

    // Find full rows
    const fullRows = [];
    for (let r = 0; r < ROWS; r++) {
      if (this.board[r].every(c => c !== null)) fullRows.push(r);
    }

    if (fullRows.length) {
      this.animRows  = fullRows;
      this.flashTimer = this.flashDur;
    } else {
      this.nextPiece();
    }
  }

  clearLines(rows) {
    const boardRect = this.canvas.getBoundingClientRect();
    spawnLineParticles(rows, boardRect);

    rows.sort((a, b) => b - a).forEach(r => {
      this.board.splice(r, 1);
      this.board.unshift(Array(COLS).fill(null));
    });

    const cleared = rows.length;
    const bonus   = LINE_POINTS[cleared] * this.level;
    this.score += bonus;
    this.lines += cleared;

    const newLevel = Math.floor(this.lines / 10) + 1;
    if (newLevel > this.level) {
      this.level = newLevel;
      this.showLevelToast();
    }

    if (this.score > this.highScore) {
      this.highScore = this.score;
      localStorage.setItem('tetris_hs', this.highScore);
    }

    this.updateUI();
    this.nextPiece();
  }

  nextPiece() {
    this.current   = this.next;
    this.next      = this.spawn();
    this.holdUsed  = false;
    this.lockDelay = 0;
    this.dropTimer = 0;

    if (this.collides(this.current.shape, this.current.x, this.current.y)) {
      this.triggerGameOver();
    }
  }

  /* ── Level toast ─────────────────────────────────────────────── */
  showLevelToast() {
    const t = document.getElementById('level-toast');
    t.textContent = `Level ${this.level}!`;
    t.classList.remove('hidden', 'show');
    void t.offsetWidth; // reflow
    t.classList.add('show');
    setTimeout(() => { t.classList.remove('show'); t.classList.add('hidden'); }, 900);
  }

  /* ── Game Over ───────────────────────────────────────────────── */
  triggerGameOver() {
    this.gameOver = true;
    if (this.score > parseInt(localStorage.getItem('tetris_hs') || '0')) {
      localStorage.setItem('tetris_hs', this.score);
    }
  }

  /* ── UI helpers ──────────────────────────────────────────────── */
  updateScore() {
    document.getElementById('score').textContent = this.score;
    if (this.score > this.highScore) {
      this.highScore = this.score;
      document.getElementById('high-score').textContent = this.highScore;
    }
  }

  updateUI() {
    document.getElementById('score').textContent      = this.score;
    document.getElementById('high-score').textContent = this.highScore;
    document.getElementById('level').textContent      = this.level;
    document.getElementById('lines').textContent      = this.lines;
  }

  bumpStat(id) {
    const el = document.getElementById(id);
    el.classList.remove('bump');
    void el.offsetWidth;
    el.classList.add('bump');
  }

  /* ── Main update (called each frame) ─────────────────────────── */
  update(dt) {
    if (this.paused || this.gameOver) return;

    // Flash animation before clearing rows
    if (this.animRows.length) {
      this.flashTimer -= dt;
      if (this.flashTimer <= 0) {
        const rows = this.animRows;
        this.animRows = [];
        this.clearLines(rows);
      }
      return; // freeze game during flash
    }

    // Auto-drop
    const speed = LEVEL_SPEEDS[Math.min(this.level - 1, LEVEL_SPEEDS.length - 1)];
    this.dropTimer += dt;
    if (this.dropTimer >= speed) {
      this.dropTimer = 0;
      const p = this.current;
      if (!this.collides(p.shape, p.x, p.y + 1)) {
        p.y++;
        this.lockDelay = 0;
      } else {
        // On the floor: lock delay
        this.lockDelay += dt;
        if (this.lockDelay >= this.lockMax) {
          this.lockDelay = 0;
          this.lock();
        }
      }
    }
  }

  /* ══════════════════════════════════════════════════════════════
     Rendering
  ══════════════════════════════════════════════════════════════ */
  drawCell(ctx, x, y, color, alpha = 1, size = CELL) {
    const gap = 1;
    const s   = size - gap * 2;
    ctx.save();
    ctx.globalAlpha = alpha;

    // Main fill
    const hexCol = COLORS[color] || color;
    ctx.fillStyle = hexCol;
    ctx.beginPath();
    ctx.roundRect(x * size + gap, y * size + gap, s, s, 3);
    ctx.fill();

    // Inner highlight
    const grad = ctx.createLinearGradient(
      x * size + gap, y * size + gap,
      x * size + gap, y * size + gap + s
    );
    grad.addColorStop(0, 'rgba(255,255,255,.28)');
    grad.addColorStop(.5, 'rgba(255,255,255,.08)');
    grad.addColorStop(1, 'rgba(0,0,0,.25)');
    ctx.fillStyle = grad;
    ctx.beginPath();
    ctx.roundRect(x * size + gap, y * size + gap, s, s, 3);
    ctx.fill();

    // Glow
    ctx.shadowColor  = hexCol;
    ctx.shadowBlur   = 8;
    ctx.strokeStyle  = 'rgba(255,255,255,.15)';
    ctx.lineWidth    = 1;
    ctx.beginPath();
    ctx.roundRect(x * size + gap, y * size + gap, s, s, 3);
    ctx.stroke();

    ctx.restore();
  }

  drawBoard() {
    const ctx = this.ctx;
    ctx.clearRect(0, 0, this.canvas.width, this.canvas.height);

    // Grid lines
    ctx.strokeStyle = 'rgba(255,255,255,.04)';
    ctx.lineWidth = 1;
    for (let c = 0; c <= COLS; c++) {
      ctx.beginPath(); ctx.moveTo(c * CELL, 0); ctx.lineTo(c * CELL, ROWS * CELL); ctx.stroke();
    }
    for (let r = 0; r <= ROWS; r++) {
      ctx.beginPath(); ctx.moveTo(0, r * CELL); ctx.lineTo(COLS * CELL, r * CELL); ctx.stroke();
    }

    // Flash effect for rows being cleared
    const flashAlpha = this.animRows.length
      ? 0.5 + 0.5 * Math.abs(Math.sin((this.flashDur - this.flashTimer) / this.flashDur * Math.PI * 4))
      : 1;

    // Locked board cells
    for (let r = 0; r < ROWS; r++) {
      for (let c = 0; c < COLS; c++) {
        if (this.board[r][c]) {
          const isFlash = this.animRows.includes(r);
          this.drawCell(ctx, c, r, this.board[r][c], isFlash ? flashAlpha : 1);
        }
      }
    }

    if (this.animRows.length) return; // skip ghost / current during flash

    // Ghost piece
    const gy = this.ghostY();
    const p  = this.current;
    if (gy !== p.y) {
      for (let r = 0; r < p.shape.length; r++) {
        for (let c = 0; c < p.shape[r].length; c++) {
          if (!p.shape[r][c]) continue;
          this.drawCell(ctx, p.x + c, gy + r, p.color, 0.18);
        }
      }
    }

    // Current piece
    for (let r = 0; r < p.shape.length; r++) {
      for (let c = 0; c < p.shape[r].length; c++) {
        if (!p.shape[r][c]) continue;
        if (p.y + r >= 0) this.drawCell(ctx, p.x + c, p.y + r, p.color);
      }
    }
  }

  drawPreview(ctx, piece, canvasW, canvasH) {
    ctx.clearRect(0, 0, canvasW, canvasH);
    if (!piece) return;

    const shape = piece.shape;
    const rows  = shape.length, cols = shape[0].length;
    const size  = Math.min(Math.floor(canvasW / (cols + 1)), Math.floor(canvasH / (rows + 1)));
    const offX  = Math.floor((canvasW - cols * size) / 2);
    const offY  = Math.floor((canvasH - rows * size) / 2);

    // Temporarily scale drawCell
    const origDraw = (c, r, color, alpha) => {
      const gap = 1, s = size - gap * 2;
      ctx.save();
      ctx.globalAlpha = alpha ?? 1;
      const hexCol = COLORS[color] || color;
      ctx.fillStyle = hexCol;
      ctx.beginPath();
      ctx.roundRect(offX + c * size + gap, offY + r * size + gap, s, s, 3);
      ctx.fill();

      const grad = ctx.createLinearGradient(offX + c * size, offY + r * size, offX + c * size, offY + r * size + s);
      grad.addColorStop(0,  'rgba(255,255,255,.28)');
      grad.addColorStop(.5, 'rgba(255,255,255,.08)');
      grad.addColorStop(1,  'rgba(0,0,0,.25)');
      ctx.fillStyle = grad;
      ctx.beginPath();
      ctx.roundRect(offX + c * size + gap, offY + r * size + gap, s, s, 3);
      ctx.fill();

      ctx.shadowColor = hexCol; ctx.shadowBlur = 6;
      ctx.strokeStyle = 'rgba(255,255,255,.15)'; ctx.lineWidth = 1;
      ctx.beginPath();
      ctx.roundRect(offX + c * size + gap, offY + r * size + gap, s, s, 3);
      ctx.stroke();
      ctx.restore();
    };

    for (let r = 0; r < rows; r++) {
      for (let c = 0; c < cols; c++) {
        if (shape[r][c]) origDraw(c, r, piece.color);
      }
    }
  }

  render() {
    this.drawBoard();
    this.drawPreview(this.nextCtx, this.next, this.nextCanvas.width, this.nextCanvas.height);
    this.drawPreview(this.holdCtx, this.holdPiece, this.holdCanvas.width, this.holdCanvas.height);
  }

  /* ══════════════════════════════════════════════════════════════
     Input
  ══════════════════════════════════════════════════════════════ */
  bindKeys() {
    // DAS (delayed auto-shift) state
    this.das    = { left: false, right: false };
    this.dasTimer = 0;
    this.dasDelay = 170; // ms before auto-repeat
    this.arrRate  = 50;  // ms between auto-repeat moves
    this.arrTimer = 0;

    document.addEventListener('keydown', e => {
      if (!this.running) return;
      if (this.paused && e.code !== 'KeyP') return;
      switch (e.code) {
        case 'ArrowLeft':  e.preventDefault(); this.das.left  = true; this.move(-1); this.dasTimer = 0; this.arrTimer = 0; break;
        case 'ArrowRight': e.preventDefault(); this.das.right = true; this.move(1);  this.dasTimer = 0; this.arrTimer = 0; break;
        case 'ArrowDown':  e.preventDefault(); this.softDrop(); break;
        case 'ArrowUp':    e.preventDefault(); this.rotatePiece(1); break;
        case 'KeyZ':       this.rotatePiece(-1); break;
        case 'KeyX':       this.rotatePiece(1); break;
        case 'Space':      e.preventDefault(); this.hardDrop(); break;
        case 'KeyC':       this.hold(); break;
        case 'ShiftLeft':  this.hold(); break;
        case 'KeyP':       this.togglePause(); break;
      }
    });
    document.addEventListener('keyup', e => {
      if (e.code === 'ArrowLeft')  this.das.left  = false;
      if (e.code === 'ArrowRight') this.das.right = false;
    });
  }

  updateDAS(dt) {
    if (!this.das.left && !this.das.right) return;
    this.dasTimer += dt;
    if (this.dasTimer >= this.dasDelay) {
      this.arrTimer += dt;
      if (this.arrTimer >= this.arrRate) {
        this.arrTimer = 0;
        if (this.das.left)  this.move(-1);
        if (this.das.right) this.move(1);
      }
    }
  }

  togglePause() {
    if (this.gameOver) return;
    this.paused = !this.paused;
    document.getElementById('pause-overlay').classList.toggle('visible', this.paused);
  }
}

/* ══════════════════════════════════════════════════════════════
   Screen Manager
══════════════════════════════════════════════════════════════ */
function showScreen(id) {
  document.querySelectorAll('.screen').forEach(s => s.classList.remove('active'));
  document.getElementById(id).classList.add('active');
}

/* ══════════════════════════════════════════════════════════════
   Main game loop
══════════════════════════════════════════════════════════════ */
const game = new TetrisGame();
game.running = false;

function startGame() {
  game.reset();
  game.running = true;
  showScreen('screen-game');
  document.getElementById('high-score').textContent = game.highScore;
}

function endGame() {
  game.running = false;
  // Populate game-over screen
  document.getElementById('go-score').textContent = game.score;
  document.getElementById('go-level').textContent = game.level;
  document.getElementById('go-lines').textContent = game.lines;

  const storedHS = parseInt(localStorage.getItem('tetris_hs') || '0');
  const isNew = game.score > 0 && game.score >= storedHS;
  document.getElementById('new-highscore').classList.toggle('hidden', !isNew);

  showScreen('screen-gameover');
}

/* ── Button wiring ──────────────────────────────────────────── */
document.getElementById('btn-start').addEventListener('click', startGame);
document.getElementById('btn-restart').addEventListener('click', startGame);
document.getElementById('btn-menu').addEventListener('click', () => {
  game.running = false;
  showScreen('screen-start');
});
document.getElementById('btn-pause').addEventListener('click', () => game.togglePause());
document.getElementById('btn-resume').addEventListener('click', () => game.togglePause());
document.getElementById('btn-quit').addEventListener('click', () => {
  game.running = false;
  game.paused  = false;
  document.getElementById('pause-overlay').classList.remove('visible');
  showScreen('screen-start');
});

/* ── RAF loop ───────────────────────────────────────────────── */
let lastTimestamp = null;

function loop(ts) {
  if (lastTimestamp === null) lastTimestamp = ts;
  const dt = ts - lastTimestamp;
  lastTimestamp = ts;

  drawBg();
  updateParticles();

  if (game.running) {
    game.updateDAS(dt);
    game.update(dt);
    game.render();

    if (game.gameOver) endGame();
  }

  requestAnimationFrame(loop);
}

requestAnimationFrame(loop);
