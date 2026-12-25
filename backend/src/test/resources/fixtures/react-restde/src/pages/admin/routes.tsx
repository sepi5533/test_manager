import { Route } from 'react-router-dom';
import AdminPage from './AdminPage';
import FaqPage from './FaqPage';
import ApprovalsPage from './ApprovalsPage';
import ApprovalHistoryPage from './ApprovalHistoryPage';

/** Feature routes the app mounts at run time: a shared page, routes built in nested loops, an optional parameter. */
export default function routes() {
  return [
    <Route key="/admin/menus" path="/admin/menus" element={<AdminPage area="menus" />} />,
    <Route key="/admin/codes" path="/admin/codes" element={<AdminPage area="codes" />} />,
    <Route key="/approvals/history" path="/approvals/history" element={<ApprovalHistoryPage />} />,
    <Route key="/approvals/:id?" path="/approvals/:id?" element={<ApprovalsPage />} />,
    ...(['manage', 'employee'] as const).flatMap((scope) => {
      const views = scope === 'manage' ? (['list', 'new'] as const) : (['list'] as const);
      return views.map((view) => {
        const path = `/faq/${scope}${view === 'list' ? '' : `/${view}`}`;
        return <Route key={path} path={path} element={<FaqPage scope={scope} view={view} />} />;
      });
    }),
  ];
}
