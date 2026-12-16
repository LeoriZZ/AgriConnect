import { ArrowDown, ArrowUpRight, Sprout } from 'lucide-react'
import { motion } from 'motion/react'
import harvest from '../assets/harvest.png'
import { CategoryGuide } from '../features/produce/CategoryGuide'

export function HomePage() {
  return (
    <>
      <section className="hero" aria-labelledby="headline">
        <img src={harvest} alt="A farmer holding a crate of tomatoes and leafy greens in a field" />
        <motion.div className="intro" initial={{ opacity: 0.85, y: 5 }} animate={{ opacity: 1, y: 0 }}
          transition={{ duration: 0.35 }}>
          <p className="eyebrow"><Sprout size={21} aria-hidden /> From Karnataka’s farms</p>
          <h1 id="headline">Local harvests,<br /><em>closer to home.</em></h1>
          <p className="lead">Discover the produce grown around you and the people behind it.</p>
          <a className="action" href="#produce">Explore produce <ArrowDown size={19} aria-hidden /></a>
        </motion.div>
      </section>
      <CategoryGuide />
      <section id="about" className="about">
        <h2>About AgriConnect</h2>
        <div>
          <p>We’re building a direct link between farmers and households in Karnataka.
            Our goal is to help you see where your food was grown, when it was harvested
            and who set the price.</p>
          <a className="inline-flex items-center gap-2 font-semibold" href="#home">
            Back to top <ArrowUpRight size={18} aria-hidden />
          </a>
        </div>
      </section>
    </>
  )
}
