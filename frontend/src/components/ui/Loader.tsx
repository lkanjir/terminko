export default function Loader({ text = "Loading..." }) {
  return (
    <div className="flex flex-col items-center justify-center gap-3 py-12">
      <div className="h-9 w-9 animate-spin rounded-full border-4 border-slate-200 border-t-blue-600"></div>
      <p className="text-sm text-slate-500">{text}</p>
    </div>
  );
}
