import { FileText } from 'lucide-react';
import { Link } from 'react-router-dom';
import { Seo } from '../component/Seo';

/**
 * Trang "không tìm thấy" cho mọi URL không khớp route nào.
 *
 * `noindex` là phần quan trọng: nginx trả vỏ SPA với mã 200 cho mọi đường dẫn, nên chỉ có thẻ này
 * báo được cho Google rằng đây không phải trang thật (nếu không sẽ bị tính là Soft 404).
 */
export default function NotFound() {
  return (
    <div className="flex min-h-[50vh] flex-col items-center justify-center gap-4 px-6 py-16 text-center">
      <Seo title="Không tìm thấy trang - Luật Poip Legal" noindex />
      <FileText className="h-10 w-10 text-brand-primary" aria-hidden="true" />
      <h1 className="text-2xl font-semibold text-brand-ink">Không tìm thấy trang</h1>
      <p className="text-brand-muted">Trang bạn tìm không tồn tại hoặc đã được di chuyển.</p>
      <div className="flex flex-wrap justify-center gap-x-6 gap-y-2">
        <Link to="/" className="font-semibold text-brand-primary underline">
          Về trang chủ
        </Link>
        <Link to="/dich-vu" className="font-semibold text-brand-primary underline">
          Xem các dịch vụ của Luật Poip Legal
        </Link>
      </div>
    </div>
  );
}
