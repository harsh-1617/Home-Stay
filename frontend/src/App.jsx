import { BrowserRouter, Link, Route, Routes } from 'react-router-dom';
import Home from './pages/Home.jsx';
import ListingDetail from './pages/ListingDetail.jsx';
import Listings from './pages/Listings.jsx';

function NotFound() {
  return (
    <main className="home">
      <h1>Page not found</h1>
      <p>The page you were looking for does not exist.</p>
      <Link className="btn btn-secondary" to="/">
        Back to home
      </Link>
    </main>
  );
}

export default function App() {
  return (
    <BrowserRouter>
      <header className="site-header">
        <div className="site-header-inner">
          <Link className="brand" to="/">
            Home Stay
          </Link>
          <nav className="site-nav" aria-label="Main navigation">
            <Link to="/">Home</Link>
            <Link to="/listings">Browse homes</Link>
          </nav>
        </div>
      </header>

      <Routes>
        <Route path="/" element={<Home />} />
        <Route path="/listings" element={<Listings />} />
        <Route path="/listings/:id" element={<ListingDetail />} />
        <Route path="*" element={<NotFound />} />
      </Routes>
    </BrowserRouter>
  );
}
