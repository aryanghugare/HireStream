import { createBrowserRouter } from 'react-router-dom'
import { AppLayout } from '@/components/layout/AppLayout'
import { GuestOnly, RequireAuth } from '@/features/auth/RequireAuth'
import { HomePage } from '@/pages/HomePage'
import { NotFoundPage } from '@/pages/NotFoundPage'

// Pages other than the home page are loaded on first visit (smaller first download).
const loginPage = async () => ({ Component: (await import('@/pages/auth/LoginPage')).LoginPage })
const signupPage = async () => ({ Component: (await import('@/pages/auth/SignupPage')).SignupPage })
const jobsPage = async () => ({ Component: (await import('@/pages/jobs/JobsPage')).JobsPage })
const jobDetailPage = async () => ({ Component: (await import('@/pages/jobs/JobDetailPage')).JobDetailPage })
const savedJobsPage = async () => ({ Component: (await import('@/pages/jobs/SavedJobsPage')).SavedJobsPage })
const myResumesPage = async () => ({ Component: (await import('@/pages/resumes/MyResumesPage')).MyResumesPage })
const resumeEditorPage = async () => ({ Component: (await import('@/pages/resumes/ResumeEditorPage')).ResumeEditorPage })
const employerDashboardPage = async () => ({ Component: (await import('@/pages/employer/EmployerDashboardPage')).EmployerDashboardPage })
const companyFormPage = async () => ({ Component: (await import('@/pages/employer/CompanyFormPage')).CompanyFormPage })
const jobFormPage = async () => ({ Component: (await import('@/pages/employer/JobFormPage')).JobFormPage })
const receivedApplicationsPage = async () => ({ Component: (await import('@/pages/employer/ReceivedApplicationsPage')).ReceivedApplicationsPage })
const applicationReviewPage = async () => ({ Component: (await import('@/pages/employer/ApplicationReviewPage')).ApplicationReviewPage })
const applyPage = async () => ({ Component: (await import('@/pages/apply/ApplyPage')).ApplyPage })
const myApplicationsPage = async () => ({ Component: (await import('@/pages/applications/MyApplicationsPage')).MyApplicationsPage })

const adminLayout = async () => ({ Component: (await import('@/pages/admin/AdminLayout')).AdminLayout })
const adminCompaniesPage = async () => ({ Component: (await import('@/pages/admin/AdminCompaniesPage')).AdminCompaniesPage })
const adminUsersPage = async () => ({ Component: (await import('@/pages/admin/AdminUsersPage')).AdminUsersPage })
const adminJobsPage = async () => ({ Component: (await import('@/pages/admin/AdminJobsPage')).AdminJobsPage })
const adminMetadataPage = async () => ({ Component: (await import('@/pages/admin/AdminMetadataPage')).AdminMetadataPage })

export const router = createBrowserRouter([
  {
    element: <AppLayout />,
    children: [
      { index: true, element: <HomePage /> },
      {
        element: <GuestOnly />,
        children: [
          { path: 'login', lazy: loginPage },
          { path: 'signup', lazy: signupPage },
        ],
      },
      {
        // Job search needs a login (the gateway requires a token for /api/jobs).
        element: <RequireAuth />,
        children: [
          { path: 'jobs', lazy: jobsPage },
          { path: 'jobs/:id', lazy: jobDetailPage },
        ],
      },
      {
        element: <RequireAuth roles={['ROLE_JOB_SEEKER']} />,
        children: [
          { path: 'saved', lazy: savedJobsPage },
          { path: 'jobs/:id/apply', lazy: applyPage },
          { path: 'applications', lazy: myApplicationsPage },
          { path: 'resumes', lazy: myResumesPage },
          { path: 'resumes/:id', lazy: resumeEditorPage },
        ],
      },
      {
        element: <RequireAuth roles={['ROLE_EMPLOYER']} />,
        children: [
          { path: 'employer', lazy: employerDashboardPage },
          { path: 'employer/company', lazy: companyFormPage },
          { path: 'employer/jobs/new', lazy: jobFormPage },
          { path: 'employer/jobs/:id/edit', lazy: jobFormPage },
          { path: 'employer/applications', lazy: receivedApplicationsPage },
          { path: 'employer/applications/:id', lazy: applicationReviewPage },
        ],
      },
      {
        element: <RequireAuth roles={['ROLE_ADMIN']} />,
        children: [
          {
            path: 'admin',
            lazy: adminLayout,
            children: [
              { index: true, lazy: adminCompaniesPage },
              { path: 'users', lazy: adminUsersPage },
              { path: 'jobs', lazy: adminJobsPage },
              { path: 'metadata', lazy: adminMetadataPage },
            ],
          },
        ],
      },
      { path: '*', element: <NotFoundPage /> },
    ],
  },
])
