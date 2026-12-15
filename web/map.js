export function drawMap(canvas, chapter, point) {
  const ctx = canvas.getContext('2d');
  ctx.save();
  ctx.scale(canvas.width / 270, canvas.height / 210);
  ctx.fillStyle = '#283529';
  ctx.fillRect(0, 0, 270, 210);

  // The screen uses fictitious geography, rendered locally.
  ctx.strokeStyle = '#a1a78122';
  ctx.lineWidth = .55;
  for (let level = 0; level < 32; level++) {
    ctx.beginPath();
    for (let x = -4; x < 280; x += 3) {
      const y = level * 10 - 60 + Math.sin(x / 33 + level / 4) * 21
        + Math.sin(x / 17 - level / 8) * 8 + Math.cos(x / 81) * 39;
      if (x === -4) ctx.moveTo(x, y);
      else ctx.lineTo(x, y);
    }
    ctx.stroke();
  }
  ctx.strokeStyle = '#8e9a8566';
  ctx.lineWidth = 2;
  for (const [x, y] of [[15, 75], [177, 24], [262, 130], [179, 176]]) {
    ctx.beginPath();
    ctx.moveTo(x, y);
    ctx.bezierCurveTo(x + 25, y - 51, x - 115, y - 65, x - 70, y - 111);
    ctx.stroke();
  }

  const route = () => {
    ctx.beginPath();
    ctx.moveTo(-10, 177);
    ctx.bezierCurveTo(53, 186, 36, 119, 88, 125);
    ctx.bezierCurveTo(152, 136, 88, 62, 150, 68);
    ctx.bezierCurveTo(193, 72, 196, 103, 226, 72);
    ctx.quadraticCurveTo(254, 53, 280, 46);
  };
  ctx.lineWidth = 9;
  ctx.lineCap = 'round';
  ctx.strokeStyle = '#18231b';
  route();
  ctx.stroke();
  ctx.strokeStyle = chapter === 2 ? '#f5b571' : '#fc785f';
  ctx.lineWidth = 3;
  route();
  ctx.stroke();

  const stops = [[58, 143], [118, 104], [179, 79], [234, 65]];
  for (const [i, [x, y]] of stops.entries()) {
    const active = i === point % stops.length;
    ctx.beginPath();
    ctx.arc(x, y, active ? 9 : 5.5, 0, Math.PI * 2);
    ctx.fillStyle = active ? '#f6f1dc' : '#a9bd9a';
    ctx.fill();
    ctx.lineWidth = 2;
    ctx.strokeStyle = '#1e2d22';
    ctx.stroke();
    if (active) {
      ctx.fillStyle = '#26362a';
      ctx.font = 'bold 9px system-ui';
      ctx.textAlign = 'center';
      ctx.fillText(String(i + 1), x, y + 3);
    }
  }
  ctx.fillStyle = '#bec6a6';
  ctx.textAlign = 'left';
  ctx.font = '9px system-ui';
  ctx.fillText('Sotres', 42, 166);
  ctx.fillText('Tielve', 166, 113);
  ctx.fillText('Poncebos', 211, 38);
  ctx.restore();
}
