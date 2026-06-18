import { Navigate, Route, Routes } from 'react-router-dom';
import { lazy, Suspense } from 'react';
import { ReactFlowProvider } from 'reactflow';
import RequireAuth from './auth/RequireAuth';
import NavBar from './components/NavBar';

// 路由级懒加载,减小首屏 bundle
const Login = lazy(() => import('./pages/Login'));
const Designer = lazy(() => import('./pages/Designer'));
const PipelineList = lazy(() => import('./pages/PipelineList'));
const DataSourcesPage = lazy(() => import('./pages/DataSources'));

function FullScreenLoading() {
  return (
    <div className="fullscreen-loading">
      <div className="loading-spinner" />
      <span>加载中…</span>
    </div>
  );
}

export default function App() {
  return (
    <Suspense fallback={<FullScreenLoading />}>
      <NavBar />
      <Routes>
        <Route path="/login" element={<Login />} />
        <Route
          path="/pipelines"
          element={
            <RequireAuth>
              <PipelineList />
            </RequireAuth>
          }
        />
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
        <Route
          path="/designer/:pipelineId"
          element={
            <RequireAuth>
              <ReactFlowProvider>
                <Designer />
              </ReactFlowProvider>
            </RequireAuth>
          }
        />
        <Route
          path="/datasources"
          element={
            <RequireAuth>
              <DataSourcesPage />
            </RequireAuth>
          }
        />
        {/* 根路径重定向到流程列表 */}
        <Route path="/" element={<Navigate to="/pipelines" replace />} />
        {/* 未知路由统一回流程列表 */}
        <Route path="*" element={<Navigate to="/pipelines" replace />} />
      </Routes>
    </Suspense>
  );
}
