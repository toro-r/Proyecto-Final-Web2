import { Navigate, Route, Routes } from 'react-router-dom';
import Layout from './components/Layout.jsx';
import ProtectedRoute from './components/ProtectedRoute.jsx';
import { useAuth } from './context/AuthContext.jsx';
import Login from './pages/Login.jsx';
import Register from './pages/Register.jsx';
import ForgotPassword from './pages/ForgotPassword.jsx';
import Dashboard from './pages/Dashboard.jsx';
import Transactions from './pages/Transactions.jsx';
import TransactionForm from './pages/TransactionForm.jsx';
import Budgets from './pages/Budgets.jsx';
import Goals from './pages/Goals.jsx';
import Statistics from './pages/Statistics.jsx';
import Categories from './pages/Categories.jsx';
import Challenges from './pages/Challenges.jsx';
import Profile from './pages/Profile.jsx';
import AdminPanel from './pages/AdminPanel.jsx';
import NotFound from './pages/NotFound.jsx';

function HomeRedirect() {
  const { user } = useAuth();
  if (!user) return <Navigate to="/login" replace />;
  return <Navigate to={user.role === 'ADMIN' ? '/admin' : '/inicio'} replace />;
}

export default function App() {
  return (
    <Routes>
      <Route path="/login" element={<Login />} />
      <Route path="/registro" element={<Register />} />
      <Route path="/recuperar" element={<ForgotPassword />} />

      <Route element={<ProtectedRoute role="USER"><Layout /></ProtectedRoute>}>
        <Route path="/inicio" element={<Dashboard />} />
        <Route path="/movimientos" element={<Transactions />} />
        <Route path="/movimientos/nuevo" element={<TransactionForm />} />
        <Route path="/movimientos/:id/editar" element={<TransactionForm />} />
        <Route path="/presupuestos" element={<Budgets />} />
        <Route path="/metas" element={<Goals />} />
        <Route path="/estadisticas" element={<Statistics />} />
        <Route path="/categorias" element={<Categories />} />
        <Route path="/retos" element={<Challenges />} />
      </Route>

      <Route element={<ProtectedRoute role="ADMIN"><Layout /></ProtectedRoute>}>
        <Route path="/admin" element={<AdminPanel />} />
      </Route>

      <Route element={<ProtectedRoute><Layout /></ProtectedRoute>}>
        <Route path="/perfil" element={<Profile />} />
      </Route>

      <Route path="/" element={<HomeRedirect />} />
      <Route path="*" element={<NotFound />} />
    </Routes>
  );
}
