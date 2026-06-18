/**
 * ETL Web 平台 — 登录页面逻辑
 *
 * 调用后端 /api/auth/login 进行认证，成功后将 token 存入 sessionStorage
 * 并跳转到 ETL 设计器页面（designer.html）。
 */

(function () {
  'use strict';

  const form = document.getElementById('loginForm');
  const usernameInput = document.getElementById('username');
  const passwordInput = document.getElementById('password');
  const loginBtn = document.getElementById('loginBtn');
  const loginError = document.getElementById('loginError');
  const btnText = loginBtn.querySelector('.btn-text');
  const btnLoading = loginBtn.querySelector('.btn-loading');

  /** 显示错误消息 */
  function showError(msg) {
    loginError.textContent = msg;
    loginError.style.display = 'block';
  }

  /** 隐藏错误消息 */
  function hideError() {
    loginError.style.display = 'none';
  }

  /** 设置按钮加载状态 */
  function setLoading(loading) {
    loginBtn.disabled = loading;
    btnText.style.display = loading ? 'none' : 'inline';
    btnLoading.style.display = loading ? 'inline' : 'none';
  }

  /** 检查是否已登录（页面加载时自动检查） */
  function checkAuth() {
    const token = sessionStorage.getItem('etl_token');
    if (token) {
      // 有 token，验证是否仍然有效
      fetch('/api/auth/me', {
        headers: { 'Authorization': 'Bearer ' + token }
      })
      .then(function (r) { return r.json(); })
      .then(function (res) {
        if (res.code === 200 && res.data && res.data.authenticated) {
          // 已登录，直接跳转到设计器
          window.location.href = '/designer.html';
        } else {
          // token 失效，清除
          sessionStorage.removeItem('etl_token');
          sessionStorage.removeItem('etl_user');
        }
      })
      .catch(function () {
        // 网络错误，不清除 token 防止循环跳转
      });
    }
  }

  /** 登录提交处理 */
  function handleLogin(e) {
    e.preventDefault();
    hideError();

    var username = usernameInput.value.trim();
    var password = passwordInput.value;

    if (!username) { showError('请输入用户名'); return; }
    if (!password) { showError('请输入密码'); return; }

    setLoading(true);

    fetch('/api/auth/login', {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({ username: username, password: password })
    })
    .then(function (response) { return response.json(); })
    .then(function (result) {
      setLoading(false);
      if (result.code === 200) {
        // 登录成功
        sessionStorage.setItem('etl_token', result.data.token);
        sessionStorage.setItem('etl_user', result.data.username);
        window.location.href = '/designer.html';
      } else {
        showError(result.message || '登录失败，请重试');
      }
    })
    .catch(function (err) {
      setLoading(false);
      showError('网络错误，无法连接服务器');
    });
  }

  // ── 事件绑定 ──
  form.addEventListener('submit', handleLogin);

  // 回车键提交
  passwordInput.addEventListener('keydown', function (e) {
    if (e.key === 'Enter') handleLogin(e);
  });

  // 页面加载时检查登录状态
  checkAuth();

})();
