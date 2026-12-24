import { createBrowserRouter, Navigate } from "react-router-dom";

import LoginPage from "../../features/auth/pages/LoginPage";
import RegisterPage from "../../features/auth/pages/RegisterPage";
import InvitationActivationPage from "../../features/auth/pages/InvitationActivationPage";
import DashboardPage from "../../features/dashboard/pages/DashboardPage";
import FeatureUnavailablePage from "../../features/dashboard/pages/FeatureUnavailablePage";
import LeavePage from "../../features/leave/pages/LeavePage";
import AttendancePage from "../../features/attendance/pages/AttendancePage";
import ShiftPage from "../../features/shift/pages/ShiftPage";
import PayrollPage from "../../features/payroll/pages/PayrollPage";
import DocumentPage from "../../features/document/pages/DocumentPage";
import NotificationPage from "../../features/notification/pages/NotificationPage";
import SubscriptionPage from "../../features/subscription/pages/SubscriptionPage";
import PlatformPaymentReviewPage from "../../features/subscription/pages/PlatformPaymentReviewPage";
import EmployeePage from "../../features/employee/pages/EmployeePage";
import ManagerTeamPage from "../../features/employee/pages/ManagerTeamPage";
import DepartmentPage from "../../features/department/pages/DepartmentPage";
import BranchPage from "../../features/branch/pages/BranchPage";
import AppLayout from "../../layouts/AppLayout";
import { ROUTES } from "../../lib/routes";
import GuestRoute from "./GuestRoute";
import ProtectedRoute from "./ProtectedRoute";

export const router = createBrowserRouter([
  {
    path: ROUTES.HOME,
    element: <Navigate to={ROUTES.DASHBOARD} replace />,
  },
  {
    element: <GuestRoute />,
    children: [
      {
        path: ROUTES.LOGIN,
        element: <LoginPage />,
      },
      {
        path: "/register",
        element: <RegisterPage />,
      },
      {
        path: "/invite",
        element: <InvitationActivationPage />,
      },
    ],
  },
  {
    element: <ProtectedRoute />,
    children: [
      {
        element: <AppLayout />,
        children: [
          {
            path: ROUTES.DASHBOARD,
            element: <DashboardPage />,
          },
          {
            path: ROUTES.EMPLOYEES,
            element: <EmployeePage />,
          },
          {
            path: ROUTES.MY_TEAM,
            element: <ManagerTeamPage />,
          },
          {
            path: ROUTES.DEPARTMENTS,
            element: <DepartmentPage />,
          },
          {
            path: ROUTES.BRANCHES,
            element: <BranchPage />,
          },
          {
            path: ROUTES.ATTENDANCE,
            element: <AttendancePage />,
          },
          {
            path: ROUTES.LEAVES,
            element: <LeavePage />,
          },
          {
            path: ROUTES.SHIFTS,
            element: <ShiftPage />,
          },
          {
            path: ROUTES.PAYROLL,
            element: <PayrollPage />,
          },
          {
            path: ROUTES.DOCUMENTS,
            element: <DocumentPage />,
          },
          {
            path: ROUTES.NOTIFICATIONS,
            element: <NotificationPage />,
          },
          {
            path: ROUTES.SUBSCRIPTION,
            element: <SubscriptionPage />,
          },
          {
            path: ROUTES.PLATFORM_PAYMENTS,
            element: <PlatformPaymentReviewPage />,
          },
        ],
      },
    ],
  },
  {
    path: "*",
    element: <Navigate to={ROUTES.DASHBOARD} replace />,
  },
]);
