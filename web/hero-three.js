const canvas = document.getElementById('hero-three');
const motion = matchMedia('(prefers-reduced-motion: reduce)');
const largeScreen = matchMedia('(min-width: 761px)');

if (canvas && largeScreen.matches && !motion.matches) {
  import('https://cdn.jsdelivr.net/npm/three@0.187.0/build/three.module.js').then((THREE) => {
    const renderer = new THREE.WebGLRenderer({ canvas, alpha: true, antialias: true, powerPreference: 'low-power' });
    renderer.setPixelRatio(Math.min(devicePixelRatio, 1.5));
    const scene = new THREE.Scene();
    const camera = new THREE.OrthographicCamera(-1, 1, 1, -1, 0.1, 10);
    camera.position.z = 3;
    const group = new THREE.Group();
    scene.add(group);
    const points = [];
    const count = 34;
    for (let i = 0; i < count; i++) {
      const angle = i * Math.PI * 2 / count;
      const radius = .56 + .09 * Math.sin(i * 7.3);
      points.push(new THREE.Vector3(Math.cos(angle) * radius, Math.sin(angle) * radius * .77, 0));
    }
    const ring = new THREE.BufferGeometry().setFromPoints([...points, points[0]]);
    const line = new THREE.LineLoop(ring, new THREE.LineBasicMaterial({ color: 0xff8d7e, transparent: true, opacity: .46 }));
    group.add(line);
    const dotGeometry = new THREE.SphereGeometry(.012, 8, 8);
    const dotMaterial = new THREE.MeshBasicMaterial({ color: 0xffb5a8 });
    for (let i = 0; i < count; i += 4) {
      const dot = new THREE.Mesh(dotGeometry, dotMaterial);
      dot.position.copy(points[i]);
      group.add(dot);
    }
    const resize = () => {
      const { width, height } = canvas.getBoundingClientRect();
      if (!width || !height) return;
      renderer.setSize(width, height, false);
      camera.left = -width / height;
      camera.right = width / height;
      camera.updateProjectionMatrix();
    };
    new ResizeObserver(resize).observe(canvas);
    resize();
    let active = true;
    new IntersectionObserver(([entry]) => { active = entry.isIntersecting; }, { threshold: .05 }).observe(canvas);
    const animate = (time) => {
      if (!document.hidden && active) {
        group.rotation.z = time * .000035;
        group.scale.setScalar(1 + .015 * Math.sin(time * .001));
        renderer.render(scene, camera);
      }
      requestAnimationFrame(animate);
    };
    requestAnimationFrame(animate);
  }).catch(() => { canvas.hidden = true; });
}
