/** One component on several routes: the area decides what it shows. */
export default function AdminPage({ area }: { area: string }) {
  return <div>{area}</div>;
}
