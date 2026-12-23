import { describe, it, expect, vi } from 'vitest';
import { fireEvent, render, screen } from '@testing-library/react';
import ReviewList from '../src/components/ReviewList.jsx';

const reviews = [
  {
    id: 'review-1',
    studentName: 'Aarav Shah',
    ratingOverall: 4,
    ratingCleanliness: 5,
    ratingSafety: 4,
    ratingValue: 4,
    title: 'Great stay',
    body: 'Clean room and helpful owner.',
    ownerReply: 'Thanks for staying with us!',
    repliedAt: '2026-01-05T10:00:00Z',
    createdAt: '2026-01-04T10:00:00Z',
  },
];

describe('ReviewList', () => {
  it('renders review details, sub-ratings and the owner reply', () => {
    render(<ReviewList reviews={reviews} totalElements={1} totalPages={1} />);

    expect(screen.getByText('Aarav Shah')).toBeInTheDocument();
    expect(screen.getByRole('heading', { name: 'Great stay' })).toBeInTheDocument();
    expect(screen.getByText('Clean room and helpful owner.')).toBeInTheDocument();
    expect(screen.getByRole('img', { name: 'Rated 4.0 out of 5' })).toBeInTheDocument();
    expect(screen.getByText('Cleanliness')).toBeInTheDocument();
    expect(screen.getByText('5/5')).toBeInTheDocument();
    expect(screen.getByText(/Owner reply/)).toBeInTheDocument();
    expect(screen.getByText('Thanks for staying with us!')).toBeInTheDocument();
  });

  it('shows an empty state when there are no reviews', () => {
    render(<ReviewList reviews={[]} totalElements={0} totalPages={0} />);

    expect(screen.getByRole('heading', { name: 'No reviews yet' })).toBeInTheDocument();
    expect(screen.getByText('This home has not been reviewed yet.')).toBeInTheDocument();
  });

  it('reports review page changes', () => {
    const onPageChange = vi.fn();
    render(
      <ReviewList
        reviews={reviews}
        page={0}
        totalPages={2}
        totalElements={6}
        onPageChange={onPageChange}
      />,
    );

    expect(screen.getByRole('button', { name: 'Previous' })).toBeDisabled();
    fireEvent.click(screen.getByRole('button', { name: 'Next' }));

    expect(onPageChange).toHaveBeenCalledWith(1);
    expect(screen.getByText('Page 1 of 2')).toBeInTheDocument();
  });
});
