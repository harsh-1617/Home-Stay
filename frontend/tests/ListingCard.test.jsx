import { describe, it, expect } from 'vitest';
import { render, screen } from '@testing-library/react';
import { MemoryRouter } from 'react-router-dom';
import ListingCard from '../src/components/ListingCard.jsx';

const baseListing = {
  id: 'property-1',
  title: 'Cozy PG for girls in Akota',
  localityName: 'Akota',
  propertyType: 'PG',
  genderPolicy: 'FEMALE_ONLY',
  rentFrom: 9500,
  avgRating: 4.5,
  reviewCount: 3,
  bedsLeft: 2,
  coverPhotoUrl: 'https://example.test/cover.jpg',
};

function renderCard(listing) {
  return render(
    <MemoryRouter>
      <ListingCard listing={listing} />
    </MemoryRouter>,
  );
}

describe('ListingCard', () => {
  it('shows the core listing details and links to the detail page', () => {
    renderCard(baseListing);

    expect(
      screen.getByRole('heading', { name: 'Cozy PG for girls in Akota' }),
    ).toBeInTheDocument();
    expect(screen.getByText('Akota')).toBeInTheDocument();
    expect(screen.getByText('PG')).toBeInTheDocument();
    expect(screen.getByText('Girls only')).toBeInTheDocument();
    expect(screen.getByText('2 beds left')).toBeInTheDocument();
    expect(screen.getByText(/9,500/)).toBeInTheDocument();
    expect(screen.getByText('/month')).toBeInTheDocument();
    expect(screen.getByLabelText('Rated 4.5 out of 5 from 3 reviews')).toBeInTheDocument();
    expect(
      screen.getByRole('img', { name: 'Cozy PG for girls in Akota in Akota' }),
    ).toHaveAttribute('src', 'https://example.test/cover.jpg');
    expect(
      screen.getByRole('link', { name: 'View details for Cozy PG for girls in Akota' }),
    ).toHaveAttribute('href', '/listings/property-1');
  });

  it('handles missing photos, zero beds and no reviews', () => {
    renderCard({
      ...baseListing,
      coverPhotoUrl: null,
      bedsLeft: 0,
      avgRating: 0,
      reviewCount: 0,
    });

    expect(screen.getByText('No photo')).toBeInTheDocument();
    expect(screen.getByText('Full')).toBeInTheDocument();
    expect(screen.getByLabelText('No reviews yet')).toHaveTextContent('New');
  });
});
