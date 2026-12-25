import { lazy } from 'react';
import { Route } from 'react-router-dom';

const Regulations = lazy(() => import('./Regulations'));
const Courses = lazy(() => import('./Courses'));
const CourseEditor = lazy(() => import('./CourseEditor'));

const coursesPath = '/education/courses';
const catalogs = [{ path: coursesPath, Page: Courses, Editor: CourseEditor }];

/** routes from tables: [path, Page] tuples and { path, Page, Editor } records */
export function regulationRoutes() {
  const paths = [
    ['/regulations', Regulations],
    ['/regulations/:id', Regulations],
  ] as const;
  return paths.map(([path, Page]) => <Route key={path} path={path} element={<Page />} />);
}

export function catalogRoutes() {
  return catalogs.flatMap(({ path, Page, Editor }) => {
    const page = <Page />;
    const editor = <Editor />;
    return [
      <Route key={path} path={path} element={page} />,
      <Route key={path + '/new'} path={path + '/new'} element={editor} />,
    ];
  });
}
