import type { ReactElement } from 'react';
import { Navigate, Route, Routes } from 'react-router-dom';
import { ForgotPasswordPage } from '../features/auth/ForgotPasswordPage';
import { LoginPage } from '../features/auth/LoginPage';
import { ProfilePage } from '../features/auth/ProfilePage';
import { RegisterPage } from '../features/auth/RegisterPage';
import { ResetPasswordPage } from '../features/auth/ResetPasswordPage';
import { DashboardPage } from '../features/dashboard/DashboardPage';
import { FleetPage } from '../features/fleet/FleetPage';
import { StaffPage } from '../features/fleet/StaffPage';
import { HandoverDetailPage } from '../features/handovers/HandoverDetailPage';
import { HandoverListPage } from '../features/handovers/HandoverListPage';
import { HorseDetailPage } from '../features/horses/HorseDetailPage';
import { HorseCreatePage, HorseEditPage } from '../features/horses/HorseForm';
import { HorseListPage } from '../features/horses/HorseListPage';
import { NotificationsPage } from '../features/notifications/NotificationsPage';
import { RequestDetailPage } from '../features/transportation-requests/RequestDetailPage';
import { RequestListPage } from '../features/transportation-requests/RequestListPage';
import { RequestCreatePage, RequestEditPage } from '../features/transportation-requests/RequestWizard';
import { PlanningPage } from '../features/trips/PlanningPage';
import { TripDetailPage } from '../features/trips/TripDetailPage';
import { TripListPage } from '../features/trips/TripListPage';
import { AppLayout } from '../layouts/AppLayout';
import { AuthLayout } from '../layouts/AuthLayout';
import type { Role } from '../types/enums';
import { ROUTE_ACCESS } from './access';
import { GuestRoute, ProtectedRoute, RoleGuard } from './guards';
import { ForbiddenPage, NotFoundPage } from '../features/common/ErrorPages';

/** Routes in this branch cover Hàn Thành Long's assigned frontend tasks. */
export const ROUTE_ROLES: { path: string; roles?: Role[]; element: ReactElement }[] = [
  { path: 'dashboard', roles: ROUTE_ACCESS.dashboard, element: <DashboardPage /> },
  { path: 'notifications', roles: ROUTE_ACCESS.notifications, element: <NotificationsPage /> },
  { path: 'profile', roles: ROUTE_ACCESS.profile, element: <ProfilePage /> },
  { path: 'horses', roles: ROUTE_ACCESS.horses, element: <HorseListPage /> },
  { path: 'horses/new', roles: ROUTE_ACCESS['horses/new'], element: <HorseCreatePage /> },
  { path: 'horses/:id', roles: ROUTE_ACCESS['horses/:id'], element: <HorseDetailPage /> },
  { path: 'horses/:id/edit', roles: ROUTE_ACCESS['horses/:id/edit'], element: <HorseEditPage /> },
  { path: 'requests', roles: ROUTE_ACCESS.requests, element: <RequestListPage /> },
  { path: 'requests/new', roles: ROUTE_ACCESS['requests/new'], element: <RequestCreatePage /> },
  { path: 'requests/:id', roles: ROUTE_ACCESS['requests/:id'], element: <RequestDetailPage /> },
  { path: 'requests/:id/edit', roles: ROUTE_ACCESS['requests/:id/edit'], element: <RequestEditPage /> },
  { path: 'fleet', roles: ROUTE_ACCESS.fleet, element: <FleetPage /> },
  { path: 'staff', roles: ROUTE_ACCESS.staff, element: <StaffPage /> },
  { path: 'planning', roles: ROUTE_ACCESS.planning, element: <PlanningPage /> },
  { path: 'trips', roles: ROUTE_ACCESS.trips, element: <TripListPage /> },
  { path: 'trips/:id', roles: ROUTE_ACCESS['trips/:id'], element: <TripDetailPage /> },
  { path: 'handovers', roles: ROUTE_ACCESS.handovers, element: <HandoverListPage /> },
  { path: 'handovers/:id', roles: ROUTE_ACCESS['handovers/:id'], element: <HandoverDetailPage /> },
  // Reserved paths keep access rules explicit while their owning feature branches are integrated.
  { path: 'reports', roles: ROUTE_ACCESS.reports, element: <NotFoundPage /> },
  { path: 'payments', roles: ROUTE_ACCESS.payments, element: <NotFoundPage /> },
  { path: 'pricing', roles: ROUTE_ACCESS.pricing, element: <NotFoundPage /> },
  { path: 'compliance/requirements', roles: ROUTE_ACCESS['compliance/requirements'], element: <NotFoundPage /> },
];

export function AppRoutes() {
  return (
    <Routes>
      <Route element={<GuestRoute><AuthLayout /></GuestRoute>}>
        <Route path="/login" element={<LoginPage />} />
        <Route path="/register" element={<RegisterPage />} />
        <Route path="/forgot-password" element={<ForgotPasswordPage />} />
        <Route path="/reset-password" element={<ResetPasswordPage />} />
      </Route>
      <Route element={<ProtectedRoute><AppLayout /></ProtectedRoute>}>
        <Route path="/" element={<Navigate to="/dashboard" replace />} />
        {ROUTE_ROLES.map((route) => (
          <Route
            key={route.path}
            path={route.path}
            element={route.roles ? <RoleGuard roles={route.roles}>{route.element}</RoleGuard> : route.element}
          />
        ))}
        <Route path="/403" element={<ForbiddenPage />} />
        <Route path="*" element={<NotFoundPage />} />
      </Route>
    </Routes>
  );
}
