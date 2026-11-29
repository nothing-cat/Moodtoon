import { Link } from "react-router-dom";

// 잘못된 화면 주소에서는 홈으로 돌아갈 수 있게 합니다.
function NotFound() {
  return (
    <div className="page empty-page">
      <h1>페이지를 찾을 수 없습니다.</h1>
      <Link className="primary-button" to="/">
        홈으로 이동
      </Link>
    </div>
  );
}

export default NotFound;
