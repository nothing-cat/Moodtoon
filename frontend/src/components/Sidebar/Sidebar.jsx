import {Link} from 'react-router-dom'
import {query} from '../../services/apiClient.js'
import {popularGenres} from '../../services/popularGenres.js'

const boards = [['GENERAL', '일반'], ['REVIEW', '리뷰'], ['QUESTION', '질문']]

export default function Sidebar() {
  return (
    <aside className="card community-sidebar">
      <h3>인기 웹툰</h3>
      <Link to="/explore?popular=true">전체</Link>
      {popularGenres.map(({id, name}) => (
        <Link key={id} to={'/explore' + query({genreGroup: id, popular: 'true'})}>{name}</Link>
      ))}
      <hr />
      <h3><Link to="/board">게시판</Link></h3>
      {boards.map(([id, name]) => (
        <Link key={id} to={'/board?category=' + id}>{name}</Link>
      ))}
    </aside>
  )
}
