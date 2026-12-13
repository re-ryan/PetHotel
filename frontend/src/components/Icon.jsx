const paths = {
  paw: <><circle cx="7" cy="7" r="2" /><circle cx="12" cy="5" r="2" /><circle cx="17" cy="7" r="2" /><circle cx="19" cy="12" r="2" /><path d="M7.8 13.2c1.2-2.1 2.5-3.2 4.2-3.2s3 1.1 4.2 3.2c1.4 2.5-.2 5.8-3.1 5.8h-2.2c-2.9 0-4.5-3.3-3.1-5.8Z" /></>,
  shield: <><path d="M12 3 5 6v5c0 4.6 2.8 8 7 10 4.2-2 7-5.4 7-10V6l-7-3Z" /><path d="m9 12 2 2 4-4" /></>,
  arrow: <><path d="M5 12h14" /><path d="m14 7 5 5-5 5" /></>,
}

export default function Icon({ name, size = 20 }) {
  return (
    <svg aria-hidden="true" className="icon" width={size} height={size} viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="1.8" strokeLinecap="round" strokeLinejoin="round">
      {paths[name]}
    </svg>
  )
}
