import { Navigate, Route, Routes } from 'react-router-dom';
import { lazy, Suspense } from 'react';
import { ReactFlowProvider } from 'reactflow';
import RequireAuth from './auth/RequireAuth';

// 路由级懒加载,减小首屏 bundle
const Login = lazy(() => import('./pages/Login'));
const Designer = lazy(() => import('./pages/Designer'));

function FullScreenLoading() {
  return (
    <div
      style={{
        display: 'flex',
        alignItems: 'center',
        justifyContent: 'center',
        height: '100vh',
        fontFamily: 'system-ui',
        color: '#999',
      }}
    >
      加载中…
    </div>
  );
}

export default function App() {
  return (
    <Suspense fallback={<FullScreenLoading />}>
      <Routes>
        <Route path="/" element={<Login />} />
        <Route
          path="/designer"
          element={
            <RequireAuth>
              <ReactFlowProvider>
                <Designer />
              </ReactFlowProvider>
            </RequireAuth>
          }
        />
        {/* 未知路由统一回登录页 */}
        <Route path="*" element={<Navigate to="/" replace />} />
      </Routes>
    </Suspense>
  );
}
