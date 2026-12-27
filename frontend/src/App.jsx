import { BrowserRouter, Link, Navigate, Route, Routes } from 'react-router-dom';
import Navbar from './components/Navbar.jsx';
import ProtectedRoute from './components/ProtectedRoute.jsx';
import { AuthProvider } from './context/AuthContext.jsx';
import Home from './pages/Home.jsx';
import ListingDetail from './pages/ListingDetail.jsx';
import Listings from './pages/Listings.jsx';
import Login from './pages/Login.jsx';
import Profile from './pages/Profile.jsx';
import Saved from './pages/Saved.jsx';
import Signup from './pages/Signup.jsx';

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
      <AuthProvider>
        <Navbar />

        <Routes>
          <Route path="/" element={<Home />} />
          <Route path="/listings" element={<Listings />} />
          <Route path="/listings/:id" element={<ListingDetail />} />
          <Route path="/login" element={<Login />} />
          <Route path="/signup" element={<Signup />} />
          <Route element={<ProtectedRoute />}>
            <Route path="/profile" element={<Profile />} />
            <Route path="/account" element={<Navigate to="/profile" replace />} />
          </Route>
          <Route element={<ProtectedRoute roles={['STUDENT']} />}>
            <Route path="/saved" element={<Saved />} />
          </Route>
          <Route path="*" element={<NotFound />} />
        </Routes>
      </AuthProvider>
    </BrowserRouter>
  );
}
