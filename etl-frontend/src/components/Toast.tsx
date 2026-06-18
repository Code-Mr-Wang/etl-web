import { useCallback, useEffect, useRef } from 'react';

type ToastType = 'info' | 'success' | 'error';

interface ToastProps {
  /** 全局 toast:传入消息触发显示,null 则隐藏 */
  toast: string | null;
  type?: ToastType;
  onDone: () => void;
}

export default function Toast({ toast, type = 'info', onDone }: ToastProps) {
  const timerRef = useRef<ReturnType<typeof setTimeout>>();

  // 每次 toast 内容变化时启动定时隐藏
  const done = useCallback(onDone, [onDone]);

  useEffect(() => {
    if (timerRef.current) clearTimeout(timerRef.current);
    if (toast) {
      timerRef.current = setTimeout(done, 2500);
    }
    return () => {
      if (timerRef.current) clearTimeout(timerRef.current);
    };
  }, [toast, done]);

  return (
    <div
      id="toast"
      className={`toast ${type} ${toast ? 'show' : ''}`}
    >
      {toast}
    </div>
  );
}
