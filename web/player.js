import { categories, features, roadmapSections } from './features.js';
import { drawMap } from './map.js';
import { scenes, sections } from './scenes.js';

const $ = (id) => document.getElementById(id);
const theater = $('demo');
const pin = $('theater-pin');
const stage = pin.querySelector('.tour-stage');
const main = $('app-main');
const nav = $('app-nav');
const camera = $('camera');
const device = $('device');
const viewport = $('viewport');
const cursor = $('pointer');
const reducedMotion = matchMedia('(prefers-reduced-motion: reduce)');
const mobileDemo = matchMedia('(max-width: 760px), (pointer: coarse)');
const featureScenes = [0, 2, 10, 16, 23, 29, 32];
drawMap($('landing-map'), 0, 0);
const clamp = (value) => Math.min(1, Math.max(0, value));
const chapterFor = (index) => Math.max(0, featureScenes.slice(1, -1).findLastIndex((start) => index >= start));
const smooth = (value) => {
  const x = Math.max(0, Math.min(1, value));
  return x * x * (3 - 2 * x);
};
const icons = {
  users: '<circle cx="9" cy="8" r="3"/><path d="M3 19v-2a4 4 0 0 1 4-4h4a4 4 0 0 1 4 4v2m1-14a3 3 0 0 1 0 6m2 3a4 4 0 0 1 3 4v1"/>',
  alert: '<path d="m12 3 9 16H3L12 3Zm0 6v4m0 3v.1"/>',
  route: '<circle cx="5" cy="18" r="2"/><circle cx="19" cy="6" r="2"/><path d="M7 18h8a3 3 0 0 0 0-6H9a3 3 0 1 1 0-6h8"/>',
  garage: '<path d="M3 20V9l9-5 9 5v11M7 20v-8h10v8M7 16h10"/>',
  shield: '<path d="M12 3 4 6v6a9 9 0 0 0 8 9 9 9 0 0 0 8-9V6l-8-3Zm-3 9 2 2 4-4"/>',
};
const icon = (name) => '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.55" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">' + icons[name] + '</svg>';
const chapters = [['Inicio', 0], ...sections.map(([label], i) => [label, featureScenes[i + 1]]), ['Lanzamiento', 32]];
const changedRows = {
  0: [1, 'Tú', 'Todo listo. Nos vemos arriba.'],
  3: [1, 'Señal enviada', 'Dani · Vamos a parar'],
  4: [0, 'Guías', 'Canal abierto · 3 participantes'],
  5: [1, 'Vaylo', 'Entregado al recuperar el enlace'],
  7: [0, 'Marta', 'Ha salido del grupo'],
  10: [0, 'Gravilla en curva', 'Confirmado por 3 compañeros'],
  11: [1, 'Hacia Poncebos', '2 avisos filtrados'],
  12: [1, 'Observación confirmada', 'Compartida con el grupo'],
  15: [0, 'Obras', 'Compartidas · 10:28'],
  16: [1, 'Gasolinera en Arenas', 'Añadida · en 29 km'],
  18: [0, 'Lucía', 'Guía del grupo'],
  19: [0, 'Ruta del valle', '35 min · 3 de 4 votos'],
  20: [0, 'Picos-del-sábado.gpx', 'Recibido por Dani · 86 KB'],
  21: [2, 'Diario del sábado', 'Archivo exportado al móvil'],
  22: [0, '3 enlaces activos', '1 vehículo fuera del alcance estimado'],
  24: [1, '26.000 km', 'Recordatorio activado'],
  26: [1, 'P0130', 'Código de ejemplo guardado'],
  29: [1, 'Tielve', 'Ubicación compartida con vecinos'],
  30: [1, 'Vaylo', 'En espera de conexión'],
  31: [0, 'Ubicación compartida', 'En pausa'],
};

nav.innerHTML = sections.map(([title, name]) => '<div>' + icon(name) + '<span>' + title + '</span></div>').join('');
$('chapter-nav').innerHTML = chapters.map(([name, index]) =>
  '<button type="button" data-scene="' + index + '">' + name + '</button>').join('');
const chapterButtons = [...$('chapter-nav').children];

const roadmapNav = $('roadmap-nav');
const categoryIconNames = ['users', 'alert', 'route', 'garage', 'shield'];
for (const [index, category] of categories.entries()) {
  const items = features.filter((feature) => feature.category === index);
  const { id, label, intro, alt } = roadmapSections[index];
  const section = document.createElement('section');
  section.className = 'roadmap-category reveal';
  section.style.setProperty('--reveal-delay', (index % 3) * 70 + 'ms');
  section.id = 'ruta-' + id;
  section.setAttribute('aria-labelledby', 'ruta-titulo-' + id);
  const shortcut = document.createElement('a');
  shortcut.href = '#' + section.id;
  shortcut.innerHTML = icon(categoryIconNames[index]) + '<span>' + label + '</span>';
  roadmapNav.append(shortcut);
  const header = document.createElement('header');
  header.className = 'roadmap-category-header';
  const image = document.createElement('img');
  image.src = './assets/roadmap-' + id + '.webp';
  image.alt = alt;
  image.width = 1200;
  image.height = 675;
  image.loading = 'lazy';
  image.decoding = 'async';
  const copy = document.createElement('div');
  copy.className = 'roadmap-category-copy';
  const mark = document.createElement('span');
  mark.className = 'category-mark';
  mark.innerHTML = icon(categoryIconNames[index]);
  const heading = document.createElement('h3');
  heading.id = 'ruta-titulo-' + id;
  heading.textContent = category;
  const introduction = document.createElement('p');
  introduction.textContent = intro;
  const jump = document.createElement('button');
  jump.type = 'button';
  jump.className = 'watch-feature';
  jump.textContent = 'Ver capítulo en la demo ↗';
  jump.addEventListener('click', () => goToScene(items[0].id + 1, { revealTheater: true }));
  copy.append(mark, heading, introduction, jump);
  header.append(image, copy);
  const list = document.createElement('ul');
  list.className = 'roadmap-feature-list';
  for (const [featureIndex, feature] of items.entries()) {
    const row = document.createElement('li');
    row.className = 'reveal';
    row.style.setProperty('--reveal-delay', (featureIndex % 4) * 55 + 'ms');
    const title = document.createElement('h4');
    title.textContent = feature.name;
    const description = document.createElement('p');
    description.textContent = feature.description;
    const example = document.createElement('p');
    example.className = 'roadmap-example';
    const exampleLabel = document.createElement('strong');
    exampleLabel.textContent = 'En ruta';
    example.append(exampleLabel, document.createTextNode(' ' + feature.example));
    row.append(title, description, example);
    list.append(row);
  }
  const details = document.createElement('details');
  details.className = 'roadmap-details';
  const summary = document.createElement('summary');
  summary.className = 'roadmap-summary';
  summary.textContent = 'Ver ' + items.length + ' ideas de ' + label.toLowerCase();
  details.append(summary, list);
  section.append(header, details);
  $('catalog').append(section);
}
roadmapNav.hidden = false;

if (!reducedMotion.matches && 'IntersectionObserver' in window) {
  document.documentElement.classList.add('js-motion');
  const revealObserver = new IntersectionObserver((entries, observer) => {
    for (const entry of entries) {
      if (!entry.isIntersecting) continue;
      entry.target.classList.add('is-visible');
      observer.unobserve(entry.target);
    }
  }, { threshold: 0.12, rootMargin: '0px 0px -24px 0px' });
  document.querySelectorAll('.overview-intro,.network-card,.project-highlights,.journey-step,.faq-item,.roadmap-category,.roadmap-feature-list li,.footer-main')
    .forEach((element, index) => {
      element.classList.add('reveal');
      element.style.setProperty('--reveal-delay', (index % 3) * 70 + 'ms');
      revealObserver.observe(element);
    });
}

function renderVisual(type) {
  switch (type) {
    case 'home':
    case 'map':
      return '<div class="visual terrain"><canvas width="640" height="420"></canvas><span class="map-label">Picos de Europa</span><i class="map-pin"></i></div>';
    case 'network':
      return '<div class="visual network"><svg viewBox="0 0 310 180" aria-hidden="true"><path d="M52 91 151 38 264 90 156 143 52 91 264 90M151 38l5 105" /></svg><span style="--x:17%;--y:50%">Tú</span><span style="--x:49%;--y:21%">M</span><span style="--x:85%;--y:50%">D</span><span style="--x:50%;--y:79%">L</span></div>';
    case 'voice':
      return '<div class="visual soundwave"><span>Canal Guías</span><div>' + [12,25,40,28,51,70,42,60,78,50,31,42,25,14]
        .map((height, index) => '<i style="--height:' + height + 'px;--wave-offset:' + index / 2 + 'rad"></i>').join('') + '</div></div>';
    case 'chart':
      return '<div class="visual graph"><svg viewBox="0 0 310 172" preserveAspectRatio="none" aria-hidden="true"><path class="grid-line" d="M0 42h310M0 83h310M0 126h310"/><path class="plot" d="M0 122h38l22-10 30 5 26-40 24 19 29-8 26-45 21 21 22-12 30 8 42-29"/></svg><i></i></div>';
    case 'invite':
      return '<div class="visual emblem invitation"><img src="./assets/invitacion-demo.png" alt=""><span class="invite-code">SOT · 842</span><small>Código de invitación</small></div>';
    case 'weather':
      return '<div class="visual emblem weather"><span aria-hidden="true">☁</span><small>Visibilidad reducida</small></div>';
    case 'file':
      return '<div class="visual emblem document"><span>' + icon('route') + '</span><small>Datos guardados en el móvil</small></div>';
    case 'end':
      return '<div class="closing"><img src="./assets/vaylo.png" alt=""><p>Lanzamiento previsto</p><strong>Finales de 2026<br>o enero de 2027</strong><small>@vaylo.riders</small></div>';
    default:
      return '';
  }
}

function renderScene(index) {
  const scene = scenes[index];
  const { type } = scene;
  main.innerHTML = '<div class="app-scene ' + type + '">' +
    '<p class="app-kicker">' + scene.kicker + '</p><h1>' + scene.title + '</h1>' +
    renderVisual(type) +
    '<div class="app-rows">' + scene.rows.map(([title, label], row) =>
      '<div class="app-row" style="--i:' + row + '"><span class="row-index">' +
      String(row + 1).padStart(2, '0') + '</span><div><strong>' + title + '</strong><small>' + label +
      '</small></div><i></i></div>').join('') + '</div>' +
    '<div class="device-action"><div class="action-label"></div></div></div>';
  if (type === 'map' || type === 'home') drawMap(main.querySelector('canvas'), chapterFor(index), index);
  const section = chapterFor(index);
  [...nav.children].forEach((tab, i) => tab.classList.toggle('selected', i === section));
  chapterButtons.forEach((button, i) => {
    const active = Number(button.dataset.scene) <= index && (i === chapterButtons.length - 1 ||
      index < Number(chapterButtons[i + 1].dataset.scene));
    if (active) button.setAttribute('aria-current', 'step');
    else button.removeAttribute('aria-current');
  });
}

const tourTitle = $('tour-title');
const tourDescription = $('tour-description');
const tourChapter = $('tour-chapter');
const tourCount = $('tour-count');
const previous = $('tour-prev');
const next = $('tour-next');
const track = $('tour-track');
const stageLength = scenes.length;
const chapterOverlap = .78;
let lastIndex = -1;
let lastAction = null;
let cameraScale = .8;
let frame = 0;
let mobileSceneIndex = 0;

function describeScene(index) {
  const chapterIndex = chapters.findLastIndex(([, scene]) => scene <= index);
  const [chapter] = chapters[chapterIndex];
  stage.dataset.copyPlacement = chapterIndex % 2 === 0 ? 'default' : 'alternate';
  const feature = features[index - 2];
  tourChapter.textContent = feature ? chapter + ' · Función propuesta' : chapter + ' · Simulación';
  tourTitle.textContent = index === 0 ? 'Una salida con Vaylo.' :
    index === stageLength - 1 ? 'La próxima salida.' : scenes[index].title;
  tourDescription.textContent = index === 0 ?
    (mobileDemo.matches ? 'Pulsa las flechas para recorrer la app. Cada escena muestra una acción del grupo.' :
      'Desplázate para recorrer la app. Cada escena muestra una acción del grupo.') :
    index === 1 ? 'El prototipo permite crear un grupo e invitar a otros móviles por QR o código.' :
    index === stageLength - 1 ? 'Lanzamiento previsto entre diciembre de 2026 y enero de 2027. Habrá más funciones.' :
    feature.description;
  tourCount.textContent = String(index + 1).padStart(2, '0') + ' / ' + stageLength;
  previous.disabled = index === 0;
  next.disabled = index === stageLength - 1;
}

// Make the chapter swap reversible from scroll position, including when a visitor stops halfway.
function drawChapterTransition(step, motion) {
  const chapter = chapters.findLastIndex(([, start]) => start <= step);
  const boundary = chapters.findIndex(([, start], index) =>
    index > 0 && Math.abs(step - start) < chapterOverlap);
  let swap = chapter % 2;
  let opacity = 1;
  let drift = 0;
  if (motion && boundary >= 0) {
    const distance = step - chapters[boundary][1];
    const slide = smooth((distance / chapterOverlap + 1) / 2);
    swap = boundary % 2 ? slide : 1 - slide;
    opacity = smooth((Math.abs(distance) - .38) / (chapterOverlap - .38));
    drift = (chapter % 2 ? 1 : -1) * (1 - opacity) * 26;
  }
  stage.style.setProperty('--chapter-slide', String(swap));
  stage.style.setProperty('--chapter-opacity', String(opacity));
  stage.style.setProperty('--chapter-drift', drift + 'px');
  return swap;
}

// Read scroll geometry before rendering the current scene and its local progress.
function draw() {
  frame = 0;
  const rect = theater.getBoundingClientRect();
  const travel = Math.max(1, theater.offsetHeight - pin.offsetHeight);
  const progress = mobileDemo.matches ? mobileSceneIndex / (stageLength - 1) : clamp(-rect.top / travel);
  const step = mobileDemo.matches ? mobileSceneIndex + .64 : progress * stageLength;
  const index = mobileDemo.matches ? mobileSceneIndex : Math.min(stageLength - 1, Math.floor(step));
  const phase = mobileDemo.matches ? .64 : step - index;
  const tapped = mobileDemo.matches || phase >= .57;
  if (index !== lastIndex) {
    renderScene(index);
    describeScene(index);
    lastIndex = index;
    lastAction = null;
  }
  if (lastAction !== tapped) {
    const scene = scenes[index];
    main.classList.toggle('acted', tapped);
    main.querySelector('.action-label').textContent = tapped ? '✓  ' + scene.result : scene.action;
    const change = changedRows[index];
    if (change) {
      const [row, title, note] = change;
      const element = main.querySelectorAll('.app-row')[row];
      const [originalTitle, originalNote] = scene.rows[row];
      element.querySelector('strong').textContent = tapped ? title : originalTitle;
      element.querySelector('small').textContent = tapped ? note : originalNote;
      element.classList.toggle('row-updated', tapped);
    }
    lastAction = tapped;
  }
  const motion = !reducedMotion.matches;
  const phoneSide = drawChapterTransition(step, motion);
  const enter = smooth(phase / .22);
  const focus = smooth((phase - .23) / .31) * (1 - smooth((phase - .78) / .22));
  const direction = 1 - 2 * phoneSide;
  const narrowLayout = window.innerWidth <= 600;
  device.style.setProperty('--phone-y', direction * (narrowLayout ? 5 : 20) + 'deg');
  device.style.setProperty('--phone-x', (narrowLayout ? direction * 9 : 4 + (motion ? 1.5 * focus : 0)) + 'deg');
  device.style.setProperty('--shadow-x', direction * (narrowLayout ? 8 : 24) + 'px');
  device.style.setProperty('--back-shadow-x', direction * (narrowLayout ? 10 : 27) + 'px');
  const zoom = 1 + (motion ? focus * (index === stageLength - 1 ? .06 : .14) : 0);
  camera.style.transform = 'translate(' + (motion ? (-8 + (index % 3) * 8) * focus : 0) +
    'px,' + (motion ? (-10 * focus + 12 * (1 - enter)) : 0) + 'px) scale(' + cameraScale * zoom + ')';
  main.style.setProperty('--intro', motion ? String(.75 + .25 * enter) : '1');
  main.style.setProperty('--shift', motion ? (1 - enter) * 12 + 'px' : '0px');
  main.style.setProperty('--wave-phase', (motion ? phase * 25 : 0) + 'rad');
  main.style.setProperty('--route-offset', motion ? String(-phase * 32) : '0');

  const tabX = 37 + chapterFor(index) * 69;
  const move = smooth((phase - .18) / .39);
  const x = tabX + (243 - tabX) * move;
  const y = 665 + (594 - 665) * move;
  const ping = Math.max(0, (phase - .57) / .22);
  const fade = smooth(phase / .17) * (1 - smooth((phase - .85) / .15));
  cursor.style.transform = 'translate(' + x + 'px,' + y + 'px) scale(' + (1 - .24 * Math.sin(Math.PI * Math.min(1, ping * 3))) + ')';
  cursor.style.opacity = motion && progress < 1 ? String(fade) : '0';
  cursor.style.setProperty('--ping', String(.62 + ping * 1.9));
  cursor.style.setProperty('--ring', tapped && ping < 1 ? String(1 - ping) : '0');


  track.style.setProperty('--progress', progress * 100 + '%');
}

function requestDraw() {
  if (!frame) frame = requestAnimationFrame(draw);
}

function goToScene(index, { revealTheater = false } = {}) {
  const targetIndex = Math.max(0, Math.min(stageLength - 1, index));
  if (mobileDemo.matches) {
    mobileSceneIndex = targetIndex;
    requestDraw();
    if (revealTheater) {
      theater.scrollIntoView({ behavior: reducedMotion.matches ? 'instant' : 'smooth', block: 'start' });
    }
    return;
  }
  const travel = theater.offsetHeight - pin.offsetHeight;
  const start = window.scrollY + theater.getBoundingClientRect().top;
  window.scrollTo({
    top: start + travel * (targetIndex + .64) / stageLength,
    behavior: reducedMotion.matches || targetIndex === stageLength - 1 ? 'instant' : 'smooth',
  });
}

$('chapter-nav').addEventListener('click', (event) => {
  const button = event.target.closest('button');
  if (button) goToScene(Number(button.dataset.scene));
});
let gestureLocked = false;
let gestureTimer;
let touchStartY = null;
function advanceOneScene(direction) {
  if (gestureLocked) return;
  gestureLocked = true;
  goToScene(Math.max(0, Math.min(stageLength - 1, lastIndex + direction)));
  clearTimeout(gestureTimer);
  gestureTimer = setTimeout(() => { gestureLocked = false; }, 750);
}
theater.addEventListener('wheel', (event) => {
  if (mobileDemo.matches || event.ctrlKey || Math.abs(event.deltaY) < Math.abs(event.deltaX)) return;
  if (lastIndex >= stageLength - 1) return;
  const direction = Math.sign(event.deltaY);
  if (direction < 0 && lastIndex <= 0) return;
  event.preventDefault();
  advanceOneScene(direction);
}, { passive: false });
pin.addEventListener('touchstart', (event) => {
  if (mobileDemo.matches) return;
  if (event.touches.length === 1) touchStartY = event.touches[0].clientY;
}, { passive: true });
pin.addEventListener('touchmove', (event) => {
  if (mobileDemo.matches || touchStartY === null) return;
  if (lastIndex >= stageLength - 1) return;
  const delta = touchStartY - event.touches[0].clientY;
  if (delta < 0 && lastIndex <= 0) return;
  event.preventDefault();
}, { passive: false });
pin.addEventListener('touchend', (event) => {
  if (mobileDemo.matches || touchStartY === null) return;
  const endY = event.changedTouches[0]?.clientY ?? touchStartY;
  const delta = touchStartY - endY;
  touchStartY = null;
  if (Math.abs(delta) <= 24 || lastIndex >= stageLength - 1) return;
  const direction = Math.sign(delta);
  if (direction < 0 && lastIndex <= 0) return;
  advanceOneScene(direction);
}, { passive: true });
previous.addEventListener('click', () => goToScene(Math.max(0, (mobileDemo.matches ? mobileSceneIndex : lastIndex) - 1)));
next.addEventListener('click', () => goToScene(Math.min(stageLength - 1, (mobileDemo.matches ? mobileSceneIndex : lastIndex) + 1)));
window.addEventListener('scroll', requestDraw, { passive: true });
reducedMotion.addEventListener('change', requestDraw);
mobileDemo.addEventListener('change', (event) => {
  theater.classList.toggle('is-mobile', event.matches);
  if (event.matches && lastIndex >= 0) mobileSceneIndex = lastIndex;
  touchStartY = null;
  lastIndex = -1;
  lastAction = null;
  requestDraw();
});

pin.hidden = false;
theater.classList.add('is-ready');
theater.classList.toggle('is-mobile', mobileDemo.matches);
new ResizeObserver(() => {
  cameraScale = Math.min(viewport.clientHeight / 856, viewport.clientWidth / 416, 1.06);
  requestDraw();
}).observe(viewport);
requestDraw();
