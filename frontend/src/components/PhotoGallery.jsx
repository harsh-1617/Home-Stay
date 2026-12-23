import { useState } from 'react';

export default function PhotoGallery({ photos = [] }) {
  const [selectedIndex, setSelectedIndex] = useState(0);
  const galleryPhotos = Array.isArray(photos) ? photos : [];

  if (galleryPhotos.length === 0) {
    return (
      <div className="photo-gallery photo-gallery-empty" role="img" aria-label="No photos available">
        <p>No photos available</p>
      </div>
    );
  }

  const activeIndex = selectedIndex < galleryPhotos.length ? selectedIndex : 0;
  const selected = galleryPhotos[activeIndex];

  return (
    <div className="photo-gallery">
      <div className="photo-gallery-main">
        <img
          src={selected.url}
          alt={selected.caption || `Photo ${activeIndex + 1} of ${galleryPhotos.length}`}
        />
      </div>

      {galleryPhotos.length > 1 && (
        <div className="photo-gallery-thumbs" aria-label="Listing photos">
          {galleryPhotos.map((photo, index) => (
            <button
              key={photo.id || `${photo.url}-${index}`}
              type="button"
              className={
                index === activeIndex ? 'photo-thumb photo-thumb-active' : 'photo-thumb'
              }
              onClick={() => setSelectedIndex(index)}
              aria-label={`Show photo ${index + 1}${photo.caption ? `: ${photo.caption}` : ''}`}
              aria-pressed={index === activeIndex}
            >
              <img src={photo.thumbUrl || photo.url} alt="" loading="lazy" />
            </button>
          ))}
        </div>
      )}
    </div>
  );
}
