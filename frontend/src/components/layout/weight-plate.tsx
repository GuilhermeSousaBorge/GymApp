export function WeightPlate({ className }: { className?: string }) {
  return (
    <svg viewBox="0 0 600 600" aria-hidden="true" className={className}>
      <circle cx="300" cy="300" r="300" className="fill-foreground" />
      <circle cx="300" cy="300" r="272" fill="none" stroke="#44403c" strokeWidth="6" />
      <circle cx="300" cy="300" r="150" fill="none" stroke="#44403c" strokeWidth="6" />
      <circle cx="300" cy="300" r="92" className="fill-primary" stroke="#d99a00" strokeWidth="8" />
      <circle cx="300" cy="300" r="30" className="fill-foreground" />
      <text x="300" y="112" textAnchor="middle" fontSize="76" fontWeight="700" fill="#ffffff" className="font-heading">
        20 KG
      </text>
    </svg>
  );
}