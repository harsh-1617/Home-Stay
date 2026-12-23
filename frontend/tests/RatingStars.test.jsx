import { describe, it, expect } from 'vitest';
import { render, screen } from '@testing-library/react';
import RatingStars from '../src/components/RatingStars.jsx';

describe('RatingStars', () => {
  it('shows an accessible rating label and value', () => {
    render(<RatingStars rating={4.5} />);

    expect(screen.getByRole('img', { name: 'Rated 4.5 out of 5' })).toBeInTheDocument();
    expect(screen.getByText('4.5')).toBeInTheDocument();
  });

  it('shows a no-reviews state for zero ratings', () => {
    render(<RatingStars rating={0} />);

    expect(screen.getByRole('img', { name: 'No reviews yet' })).toHaveTextContent('New');
  });
});
