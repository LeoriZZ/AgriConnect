import logo from '../assets/logo.svg'

export function Brand() {
  return <a href="#home" className="brand" aria-label="AgriConnect home">
    <img width="44" height="42" alt="" src={logo} />
    <span>Agri<span>Connect</span></span>
  </a>
}
