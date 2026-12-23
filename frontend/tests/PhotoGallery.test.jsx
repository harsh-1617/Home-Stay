import { describe, it, expect } from 'vitest';
import { fireEvent, render, screen } from '@testing-library/react';
import PhotoGallery from '../src/components/PhotoGallery.jsx';

const photos = [
  {
    id: 'photo-1',
    url: 'https://example.test/full-1.jpg',
    thumbUrl: 'https://example.test/thumb-1.jpg',
    caption: 'Front view',
    cover: true,
  },
  {
    id: 'photo-2',
    url: 'https://example.test/full-2.jpg',
    thumbUrl: 'https://example.test/thumb-2.jpg',
    caption: 'Bedroom',
    cover: false,
  },
];

describe('PhotoGallery', () => {
  it('shows the first photo and switches when a thumbnail is clicked', () => {
    render(<PhotoGallery photos={photos} />);

    expect(screen.getByRole('img', { name: 'Front view' })).toHaveAttribute(
      'src',
      'https://example.test/full-1.jpg',
    );

    const secondThumb = screen.getByRole('button', { name: 'Show photo 2: Bedroom' });
    fireEvent.click(secondThumb);

    expect(screen.getByRole('img', { name: 'Bedroom' })).toHaveAttribute(
      'src',
      'https://example.test/full-2.jpg',
    );
    expect(secondThumb).toHaveAttribute('aria-pressed', 'true');
  });

  it('shows a clear placeholder when there are no photos', () => {
    render(<PhotoGallery photos={[]} />);

    expect(screen.getByRole('img', { name: 'No photos available' })).toHaveTextContent(
      'No photos available',
    );
  });
});
