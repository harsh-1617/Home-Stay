const inrFormatter = new Intl.NumberFormat('en-IN', {
  style: 'currency',
  currency: 'INR',
  maximumFractionDigits: 0,
});

export function formatINR(amount) {
  const value = Number(amount);
  if (amount === null || amount === undefined || !Number.isFinite(value)) {
    return '—';
  }
  return inrFormatter.format(value);
}

export function formatRating(rating) {
  const value = Number(rating);
  return value > 0 ? value.toFixed(1) : 'New';
}

export function formatPropertyType(type) {
  const labels = {
    FLAT: 'Flat',
    HOUSE: 'House',
    PG: 'PG',
    HOSTEL: 'Hostel',
  };
  return labels[type] || type || '';
}

export function formatGenderPolicy(policy) {
  const labels = {
    ANY: 'Co-ed',
    MALE_ONLY: 'Boys only',
    FEMALE_ONLY: 'Girls only',
  };
  return labels[policy] || policy || '';
}

export function formatBedsLeft(bedsLeft) {
  const count = Number(bedsLeft);
  if (!Number.isFinite(count) || count <= 0) {
    return 'Full';
  }
  return `${count} ${count === 1 ? 'bed' : 'beds'} left`;
}

export function formatRoomType(roomType) {
  const labels = {
    PRIVATE: 'Private room',
    SHARED: 'Shared room',
  };
  return labels[roomType] || roomType || '';
}

const istDateFormatter = new Intl.DateTimeFormat('en-IN', {
  timeZone: 'Asia/Kolkata',
  day: 'numeric',
  month: 'short',
  year: 'numeric',
});

export function formatDate(value) {
  if (!value) {
    return '—';
  }
  const date = new Date(value);
  if (Number.isNaN(date.getTime())) {
    return '—';
  }
  return istDateFormatter.format(date);
}
