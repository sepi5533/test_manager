import { createRoot } from 'react-dom/client';
import { createBrowserRouter, RouterProvider } from 'react-router-dom';
import RestdeListPage from '@/pages/restde/RestdeListPage';
import RestdeRegistPage from '@/pages/restde/RestdeRegistPage';

const router = createBrowserRouter([
  { path: '/restde', element: <RestdeListPage /> },
  { path: '/restde/new', element: <RestdeRegistPage /> },
]);

createRoot(document.getElementById('root')!).render(<RouterProvider router={router} />);
