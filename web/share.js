const button = document.getElementById('share-whatsapp');
const siteUrl = 'https://iraitzzz.github.io/Vaylo/';
const message = `Descubre Vaylo: en contacto, sin cobertura. ${siteUrl}`;
let photo = null;

if (button && navigator.share && navigator.canShare) {
  fetch('./assets/vaylo-compartir-v2.jpg')
    .then((response) => {
      if (!response.ok) throw new Error('No se pudo cargar la imagen');
      return response.blob();
    })
    .then((blob) => {
      photo = new File([blob], 'vaylo-compartir.jpg', { type: 'image/jpeg' });
    })
    .catch(() => { photo = null; });

  button.addEventListener('click', (event) => {
    if (!photo || !navigator.canShare({ files: [photo] })) return;
    event.preventDefault();
    navigator.share({ files: [photo], text: message })
      .catch((error) => {
        if (error.name !== 'AbortError') window.open(button.href, '_blank', 'noopener,noreferrer');
      });
  });
}
