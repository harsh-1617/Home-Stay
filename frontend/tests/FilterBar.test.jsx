import { describe, it, expect, vi } from 'vitest';
import { fireEvent, render, screen } from '@testing-library/react';
import FilterBar from '../src/components/FilterBar.jsx';

const filters = {
  locality: '',
  minRent: '',
  maxRent: '',
  roomType: '',
  gender: '',
  sort: 'newest',
};

const localities = [
  { id: 'loc-1', name: 'Akota' },
  { id: 'loc-2', name: 'Alkapuri' },
];

describe('FilterBar', () => {
  it('renders filter choices and reports changes, submit and reset', () => {
    const onChange = vi.fn();
    const onSubmit = vi.fn();
    const onReset = vi.fn();

    render(
      <FilterBar
        filters={filters}
        localities={localities}
        onChange={onChange}
        onSubmit={onSubmit}
        onReset={onReset}
      />,
    );

    expect(screen.getByLabelText('Locality')).toBeInTheDocument();
    expect(screen.getByRole('option', { name: 'Akota' })).toBeInTheDocument();
    expect(screen.getByRole('option', { name: 'Cheapest first' })).toBeInTheDocument();
    expect(screen.getByRole('option', { name: 'Girls only' })).toBeInTheDocument();

    fireEvent.change(screen.getByLabelText('Locality'), { target: { value: 'loc-1' } });
    expect(onChange).toHaveBeenCalledWith({ ...filters, locality: 'loc-1' });

    fireEvent.change(screen.getByLabelText('Min rent'), { target: { value: '5000' } });
    expect(onChange).toHaveBeenCalledWith({ ...filters, minRent: '5000' });

    fireEvent.change(screen.getByLabelText('Room type'), { target: { value: 'PRIVATE' } });
    expect(onChange).toHaveBeenCalledWith({ ...filters, roomType: 'PRIVATE' });

    fireEvent.change(screen.getByLabelText('Gender policy'), {
      target: { value: 'FEMALE_ONLY' },
    });
    expect(onChange).toHaveBeenCalledWith({ ...filters, gender: 'FEMALE_ONLY' });

    fireEvent.change(screen.getByLabelText('Sort by'), { target: { value: 'cheapest' } });
    expect(onChange).toHaveBeenCalledWith({ ...filters, sort: 'cheapest' });

    fireEvent.click(screen.getByRole('button', { name: 'Apply filters' }));
    expect(onSubmit).toHaveBeenCalledTimes(1);

    fireEvent.click(screen.getByRole('button', { name: 'Reset' }));
    expect(onReset).toHaveBeenCalledTimes(1);
  });
});
