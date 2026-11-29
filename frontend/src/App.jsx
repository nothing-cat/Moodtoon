import { BrowserRouter, Link, Route, Routes } from 'react-router-dom'

export default function App() {
  return (
    <BrowserRouter>
      <nav>
        <Link to="/">홈</Link>{' · '}
        <Link to="/explore">웹툰 탐색</Link>
      </nav>

      <main>
        <Routes>
          <Route path="/" element={<h1>무드툰 홈</h1>} />
          <Route path="/explore" element={<h1>웹툰 탐색</h1>} />
        </Routes>
      </main>
    </BrowserRouter>
  )
}