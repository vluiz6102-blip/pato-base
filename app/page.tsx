const mapsUrl = "https://share.google/NbPCRspvuPbfr0Y59";

function ArrowUpRight() {
  return <svg viewBox="0 0 24 24" aria-hidden="true"><path d="M7 17 17 7M7 7h10v10" /></svg>;
}
function Mark() {
  return <span className="brand-mark" aria-hidden="true"><span>P</span><i /></span>;
}

export default function Home() {
  return (
    <main>
      <header className="site-header">
        <a className="brand" href="#inicio" aria-label="Pato-base Construções, início">
          <Mark />
          <span className="brand-copy"><strong>PATO-BASE</strong><small>CONSTRUÇÕES</small></span>
        </a>
        <nav aria-label="Navegação principal">
          <a href="#sobre">A empresa</a>
          <a href="#atuacao">Atuação</a>
          <a href="#localizacao">Localização</a>
        </nav>
        <a className="header-cta" href={mapsUrl} target="_blank" rel="noreferrer">Como chegar <ArrowUpRight /></a>
      </header>

      <section className="hero" id="inicio">
        <div className="hero-image" role="img" aria-label="Imagem ilustrativa de arquitetura e construção" />
        <div className="hero-shade" />
        <div className="hero-content">
          <div className="eyebrow"><span /> CONSTRUÇÃO CIVIL · PATO BRANCO, PR</div>
          <h1>Construir é dar<br /><em>forma ao futuro.</em></h1>
          <p>Pato-base Construções. Presença local e atuação no segmento de construção civil e alvenaria.</p>
          <div className="hero-actions">
            <a className="button button-light" href="#sobre">Conheça a empresa <ArrowUpRight /></a>
            <a className="text-link light-link" href={mapsUrl} target="_blank" rel="noreferrer">Ver no Google Maps <ArrowUpRight /></a>
          </div>
        </div>
        <div className="hero-note"><span>01 / 03</span><i /> CONSTRUÇÃO COM PROPÓSITO</div>
      </section>

      <section className="intro section-wrap" id="sobre">
        <div className="section-kicker">01 — SOBRE A PATO-BASE</div>
        <div className="intro-grid">
          <h2>Uma empresa<br />de <em>construção.</em></h2>
          <div className="intro-copy">
            <p className="lead">A Pato-base Construções está localizada em Pato Branco, no Paraná, e atua no segmento de construção civil e alvenaria.</p>
            <p>Este espaço apresenta a empresa e facilita o contato de quem procura seus serviços. Para confirmar disponibilidade, escopo de trabalho e solicitar informações, entre em contato diretamente com a equipe.</p>
            <a className="text-link" href={mapsUrl} target="_blank" rel="noreferrer">Encontrar a Pato-base <ArrowUpRight /></a>
          </div>
        </div>
      </section>

      <section className="work-section" id="atuacao">
        <div className="section-wrap">
          <div className="work-heading">
            <div><div className="section-kicker">02 — ÁREA DE ATUAÇÃO</div><h2>Construção civil<br /><em>e alvenaria.</em></h2></div>
            <p>Informações institucionais sobre a área de atuação identificada para a empresa. Detalhes de serviços específicos devem ser confirmados diretamente com a Pato-base.</p>
          </div>
          <div className="work-photo-grid">
            <article className="work-photo work-photo-large">
              <div className="photo-one" />
              <div className="photo-caption"><span>01</span><strong>Construção civil</strong><small>Imagem ilustrativa</small></div>
            </article>
            <article className="work-photo">
              <div className="photo-two" />
              <div className="photo-caption"><span>02</span><strong>Alvenaria</strong><small>Imagem ilustrativa</small></div>
            </article>
          </div>
          <p className="image-disclaimer">As fotografias desta página são ilustrativas e não representam obras realizadas pela empresa.</p>
        </div>
      </section>

      <section className="location-section section-wrap" id="localizacao">
        <div className="location-card">
          <div className="location-copy">
            <div className="section-kicker">03 — ONDE ESTAMOS</div>
            <h2>Perto de você.<br /><em>Em Pato Branco.</em></h2>
            <p>Encontre a Pato-base Construções em Fraron, Pato Branco, Paraná. Abra o mapa para consultar a localização e traçar sua rota.</p>
            <a className="button button-dark" href={mapsUrl} target="_blank" rel="noreferrer">Abrir localização <ArrowUpRight /></a>
          </div>
          <a className="map-preview" href={mapsUrl} target="_blank" rel="noreferrer" aria-label="Abrir localização da Pato-base no Google Maps">
            <div className="map-grid" />
            <div className="map-road road-a" /><div className="map-road road-b" /><div className="map-road road-c" />
            <div className="map-pin"><span /></div>
            <div className="map-label"><strong>PATO-BASE</strong><small>FRARON · PATO BRANCO / PR</small></div>
            <span className="map-open">ABRIR MAPA <ArrowUpRight /></span>
          </a>
        </div>
      </section>

      <footer className="footer">
        <a className="brand footer-brand" href="#inicio"><Mark /><span className="brand-copy"><strong>PATO-BASE</strong><small>CONSTRUÇÕES</small></span></a>
        <span>Construção civil · Pato Branco, Paraná</span>
        <a href={mapsUrl} target="_blank" rel="noreferrer">Google Maps <ArrowUpRight /></a>
        <small>© {new Date().getFullYear()} Pato-base Construções.</small>
      </footer>
    </main>
  );
}