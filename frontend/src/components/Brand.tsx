import logo from '../assets/logo.svg'

export function Brand() {
  return (
    <a href="#home" className="brand inline-flex items-center gap-2.5">
      <img width="42" height="42" alt="" src={logo} />
      <span>Agri<span className="text-green">Connect</span></span>
    </a>
  )
}
