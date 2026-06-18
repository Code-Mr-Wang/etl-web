/**
 * ETL Web 平台 — ETL 管道设计器
 * 使用 React 18 + React Flow 11 + htm (JSX-less templating)
 * 依赖：React, ReactDOM, htm, ReactFlow (通过 <script> 全局加载)
 */
(function() {
  'use strict';

  // ── 安全初始化 ──────────────────────────────────────
  var ERR = [];
  function checkGlobal(name, obj) {
    if (typeof obj === 'undefined') {
      ERR.push('缺少依赖: ' + name + ' 未加载');
      return false;
    }
    return true;
  }

  if (!checkGlobal('React', typeof window.React === 'undefined' ? undefined : window.React)) return showFatal();
  if (!checkGlobal('ReactDOM', typeof window.ReactDOM === 'undefined' ? undefined : window.ReactDOM)) return showFatal();
  if (!checkGlobal('htm', typeof window.htm === 'undefined' ? undefined : window.htm)) return showFatal();
  if (!checkGlobal('ReactFlow', typeof window.ReactFlow === 'undefined' ? undefined : window.ReactFlow)) return showFatal();

  var React = window.React;
  var ReactDOM = window.ReactDOM;
  var htm = window.htm;

  var useState = React.useState, useEffect = React.useEffect, useRef = React.useRef;
  var useCallback = React.useCallback, useMemo = React.useMemo, useReducer = React.useReducer;
  var createRoot = ReactDOM.createRoot;

  // htm 把模板里的 style="a:b;c:d" 当作字符串透传给 React，
  // 而 React 要求 style 是对象，否则抛出 "Minified React error #62"。
  // 这里包一层 createElement，把字符串 style 自动解析为对象（含 kebab→camelCase）。
  function h(type, props) {
    if (props && typeof props.style === 'string') {
      var obj = {};
      props.style.split(';').forEach(function(kv) {
        var idx = kv.indexOf(':');
        if (idx > -1) {
          var key = kv.slice(0, idx).trim();
          if (key) {
            var camelKey = key.replace(/-([a-z])/g, function(_, c) { return c.toUpperCase(); });
            obj[camelKey] = kv.slice(idx + 1).trim();
          }
        }
      });
      props.style = obj;
    }
    return React.createElement.apply(React, arguments);
  }
  var html = htm.bind(h);

  var RF = window.ReactFlow;
  var ReactFlow = RF.default || RF.ReactFlow;
  var ReactFlowProvider = RF.ReactFlowProvider;
  var useNodesState = RF.useNodesState, useEdgesState = RF.useEdgesState;
  var addEdge = RF.addEdge;
  var Controls = RF.Controls, Background = RF.Background, MiniMap = RF.MiniMap;
  var Handle = RF.Handle, Position = RF.Position, useReactFlow = RF.useReactFlow;

  function showFatal() {
    var el = document.getElementById('root');
    if (el) {
      el.innerHTML = '<div style="padding:40px;font-family:system-ui;color:#d32f2f;">' +
        '<h2>❌ 初始化失败</h2>' +
        ERR.map(function(e) { return '<p>' + e + '</p>'; }).join('') +
        '<p style="margin-top:20px;color:#999;font-size:12px;">请检查浏览器控制台 (F12) 获取详细信息</p></div>';
    }
  }

  // ════════════════════════════════════════════════════════
  // API 工具（自动携带 Bearer token）
  // ════════════════════════════════════════════════════════
  function getToken() { return sessionStorage.getItem('etl_token'); }

  function apiFetch(url, opts) {
    opts = opts || {};
    opts.headers = opts.headers || {};
    var token = getToken();
    if (token) opts.headers['Authorization'] = 'Bearer ' + token;
    return fetch(url, opts).then(function(r) {
      // 401 响应自动跳转登录页
      if (r.status === 401) {
        sessionStorage.removeItem('etl_token');
        sessionStorage.removeItem('etl_user');
        window.location.href = '/';
        throw new Error('未登录或会话已过期');
      }
      return r;
    });
  }

  var API = {
    BASE: '',
    get: function(url) { return apiFetch(API.BASE + url).then(function(r) { return r.json(); }); },
    post: function(url, body) {
      return apiFetch(API.BASE + url, {
        method: 'POST', headers: { 'Content-Type': 'application/json' }, body: JSON.stringify(body)
      }).then(function(r) { return r.json(); });
    },
    put: function(url, body) {
      return apiFetch(API.BASE + url, {
        method: 'PUT', headers: { 'Content-Type': 'application/json' }, body: JSON.stringify(body)
      }).then(function(r) { return r.json(); });
    },
    del: function(url) {
      return apiFetch(API.BASE + url, { method: 'DELETE' }).then(function(r) { return r.json(); });
    }
  };

  // ════════════════════════════════════════════════════════
  // Toast 通知
  // ════════════════════════════════════════════════════════
  function toast(msg, type) {
    type = type || 'info';
    var el = document.getElementById('toast');
    if (!el) return;
    el.textContent = msg;
    el.className = 'toast ' + type + ' show';
    setTimeout(function() { el.className = 'toast'; }, 2500);
  }

  // ════════════════════════════════════════════════════════
  // 自定义节点组件
  // ════════════════════════════════════════════════════════
  function DraftNode(props) {
    var data = props.data;
    return html`
      <div style="padding:12px 16px;text-align:center;width:140px;">
        <div style="font-size:20px;opacity:0.6;">${data.icon||'📦'} ?</div>
        <div style="margin-top:4px;font-size:11px;color:#888;">双击选择插件</div>
        ${data.source ? html`<${Handle} type="source" position=${Position.Right} />` : ''}
        ${data.target ? html`<${Handle} type="target" position=${Position.Left} />` : ''}
      </div>`;
  }

  function PinnedNode(props) {
    var data = props.data;
    var statusText = '';
    if (data.execStatus === 'RUNNING') statusText = '⏳运行中';
    else if (data.execStatus === 'COMPLETED') statusText = '✅';
    else if (data.execStatus === 'FAILED') statusText = '❌';

    var showSource = data.source || data.role === 'SOURCE' || data.role === 'PROCESSOR';
    var showTarget = data.target || data.role === 'SINK' || data.role === 'PROCESSOR';

    return html`
      <div style="padding:10px 14px;text-align:center;width:150px;color:#fff;">
        <div style="font-size:16px;font-weight:600;">${data.icon||'🔌'} ${data.label||''}</div>
        <div style="font-size:10px;opacity:0.8;margin-top:2px;">${data.role||''}</div>
        <div style="font-size:10px;margin-top:2px;" class="status-badge status-${data.execStatus||'PENDING'}">
          ${statusText}
        </div>
        ${showSource ? html`<${Handle} type="source" position=${Position.Right} style="background:#fff;border:2px solid currentColor;" />` : ''}
        ${showTarget ? html`<${Handle} type="target" position=${Position.Left} style="background:#fff;border:2px solid currentColor;" />` : ''}
      </div>`;
  }

  var nodeTypes = { draft: DraftNode, pinned: PinnedNode };

  // ════════════════════════════════════════════════════════
  // 工具箱数据
  // ════════════════════════════════════════════════════════
  var SKELETONS = [
    { role:'SOURCE', icon:'📦', label:'数据源', desc:'0入1出', cls:'source' },
    { role:'PROCESSOR', icon:'⚙️', label:'处理器', desc:'1~N入1出', cls:'processor' },
    { role:'SINK', icon:'📤', label:'输出源', desc:'1入0出', cls:'sink' },
  ];

  // ════════════════════════════════════════════════════════
  // 工具箱面板组件
  // ════════════════════════════════════════════════════════
  function ToolboxPanel(props) {
    return html`
      <div class="toolbox-panel">
        <div class="toolbox-title">🔧 元件库</div>
        ${SKELETONS.map(function(s) { return html`
          <div key=${s.role} class="toolbox-item ${s.cls}"
            draggable="true" onDragStart=${function(e) {
              e.dataTransfer.setData('application/etl-role', s.role);
              e.dataTransfer.effectAllowed = 'copy';
            }}>
            <div class="color-strip"></div>
            <span style="font-size:18px;">${s.icon}</span>
            <div>
              <div style="font-weight:600;">${s.label}</div>
              <div style="font-size:10px;color:#999;">${s.desc}</div>
            </div>
          </div>`; })}
      </div>`;
  }

  // ════════════════════════════════════════════════════════
  // 插件选择器（宫格弹窗）
  // ════════════════════════════════════════════════════════
  function PluginPicker(props) {
    var role = props.role, onSelect = props.onSelect, onClose = props.onClose;
    var _p = useState([]), plugins = _p[0], setPlugins = _p[1];
    var _s = useState(''), search = _s[0], setSearch = _s[1];

    useEffect(function() {
      API.get('/api/plugins/' + role).then(function(r) {
        if (r.code === 200) setPlugins(r.data || []);
      }).catch(function() { setPlugins([]); });
    }, [role]);

    var filtered = plugins.filter(function(p) {
      var q = search.toLowerCase();
      return !q || (p.displayName||'').toLowerCase().indexOf(q) !== -1
        || (p.id||'').toLowerCase().indexOf(q) !== -1;
    });

    var ROLE_ICONS = { SOURCE:'📦', PROCESSOR:'⚙️', SINK:'📤' };

    return html`
      <div class="modal-overlay" onClick=${function(e) { if (e.target === e.currentTarget) onClose(); }}>
        <div class="modal-box">
          <h3>选择${role === 'SOURCE' ? '数据源' : role === 'PROCESSOR' ? '处理器' : '输出源'}</h3>
          <input class="modal-search" placeholder="搜索插件..." value=${search}
            onInput=${function(e) { setSearch(e.target.value); }} />
          <div class="plugin-grid">
            ${filtered.map(function(p) { return html`
              <div key=${p.id} class="plugin-card" onClick=${function() { onSelect(p); }}>
                <div class="icon">${ROLE_ICONS[role]||'🔌'}</div>
                <div class="name">${p.displayName||p.id}</div>
                <div class="desc">${(p.description||'').substring(0,24)}</div>
              </div>`; })}
            ${filtered.length === 0 ? html`<div style="grid-column:1/-1;text-align:center;color:#999;padding:20px;">无匹配插件</div>` : ''}
          </div>
        </div>
      </div>`;
  }

  // ════════════════════════════════════════════════════════
  // 配置面板（右侧抽屉）
  // ════════════════════════════════════════════════════════
  function ConfigPanel(props) {
    var node = props.node, plugins = props.plugins, onChange = props.onChange, onClose = props.onClose;
    if (!node) return null;

    var _lc = useState(function() { return Object.assign({}, (node.data && node.data.config) || {}); });
    var localConfig = _lc[0], setLocalConfig = _lc[1];
    var plugin = plugins ? plugins.find(function(p) { return p.id === (node.data && node.data.pluginId); }) : null;
    var fields = (plugin && plugin.configSchema && plugin.configSchema.fields) || [];
    var groups = (plugin && plugin.configSchema && plugin.configSchema.groups) || [];

    var grouped = {};
    fields.forEach(function(f) {
      var g = f.group || 'basic';
      if (!grouped[g]) grouped[g] = [];
      grouped[g].push(f);
    });

    function updateField(name, value) {
      var c = Object.assign({}, localConfig);
      c[name] = value;
      setLocalConfig(c);
    }

    function handleSave() {
      onChange && onChange(Object.assign({}, node, { data: Object.assign({}, node.data, { config: localConfig }) }));
      onClose();
      toast('保存成功', 'success');
    }

    function renderField(field) {
      var val = localConfig[field.name] !== undefined ? localConfig[field.name] : (field.defaultValue !== undefined ? field.defaultValue : '');
      if (field.type === 'ENUM' && field.options) {
        return html`<select value=${val} onChange=${function(e) { updateField(field.name, e.target.value); }}>
          ${field.options.map(function(o) { return html`<option key=${o.value} value=${o.value}>${o.label}</option>`; })}
        </select>`;
      }
      if (field.type === 'BOOLEAN') {
        return html`<input type="checkbox" checked=${val === true || val === 'true'}
          onChange=${function(e) { updateField(field.name, e.target.checked); }} />`;
      }
      if (field.type === 'INTEGER') {
        return html`<input type="number" step="1" value=${val}
          onChange=${function(e) { updateField(field.name, parseInt(e.target.value, 10) || 0); }}
          placeholder=${field.placeholder||''} />`;
      }
      if (field.type === 'NUMBER') {
        return html`<input type="number" step="any" value=${val}
          onChange=${function(e) { updateField(field.name, parseFloat(e.target.value) || 0); }}
          placeholder=${field.placeholder||''} />`;
      }
      if (field.type === 'TEXT_AREA') {
        return html`<textarea rows="3" value=${val}
          onChange=${function(e) { updateField(field.name, e.target.value); }} placeholder=${field.placeholder||''} />`;
      }
      if (field.type === 'PASSWORD') {
        return html`<input type="password" value=${val}
          onChange=${function(e) { updateField(field.name, e.target.value); }} placeholder=${field.placeholder||''} />`;
      }
      return html`<input type="text" value=${val}
        onChange=${function(e) { updateField(field.name, e.target.value); }} placeholder=${field.placeholder||''} />`;
    }

    return html`
      <div class="config-drawer">
        <div class="config-header">
          <div>
            <div style="font-weight:600;">${(plugin && plugin.displayName) || '配置'}</div>
            <div style="font-size:11px;color:#999;">${(node.data && node.data.label) || node.id}</div>
          </div>
          <button onClick=${onClose} style="background:none;border:none;font-size:18px;cursor:pointer;">✕</button>
        </div>
        <div class="config-body">
          ${Object.keys(grouped).map(function(gname) { return html`
            <div key=${gname} class="field-group">
              <div class="field-group-title">${(groups.find(function(g) { return g.name === gname; }) || {}).label || gname}</div>
              ${grouped[gname].map(function(f) { return html`
                <label key=${f.name}>${f.label} ${f.required ? html`<span style="color:red;">*</span>` : ''}</label>
                ${renderField(f)}
              `; })}
            </div>`; })}
          ${fields.length === 0 ? html`<div style="color:#999;padding:20px;text-align:center;">该插件无配置项</div>` : ''}
        </div>
        <div class="config-footer">
          <button onClick=${onClose} style="padding:6px 16px;border:1px solid #ccc;border-radius:6px;background:#fff;cursor:pointer;">取消</button>
          <button onClick=${handleSave} class="primary" style="padding:6px 16px;border-radius:6px;background:#1976d2;color:#fff;border:none;cursor:pointer;">确定</button>
        </div>
      </div>`;
  }

  // ════════════════════════════════════════════════════════
  // 日志面板
  // ════════════════════════════════════════════════════════
  function LogPanel(props) {
    var visible = props.visible, lines = props.lines, onClear = props.onClear, onClose = props.onClose;
    var bottomRef = useRef(null);
    useEffect(function() {
      if (bottomRef.current) bottomRef.current.scrollIntoView({ behavior: 'smooth' });
    }, [lines]);

    if (!visible) return null;
    return html`
      <div class="log-panel">
        <div class="log-header">
          <span>📋 执行日志 (${lines.length} 条)</span>
          <div style="display:flex;gap:8px;">
            <button onClick=${onClear} style="background:none;border:none;color:#aaa;cursor:pointer;font-size:12px;">清空</button>
            <button onClick=${onClose} style="background:none;border:none;color:#aaa;cursor:pointer;font-size:14px;">✕</button>
          </div>
        </div>
        <div class="log-messages">
          ${lines.map(function(l, i) { return html`
            <div key=${i} class="log-line log-${(l.level||'info').toLowerCase()}">
              [${(l.timestamp||'').substring(11,23)||''}] ${l.type === 'nodeStatus' ? '● ' : ''}${l.message||''} ${l.status||''}
            </div>`; })}
          <div ref=${bottomRef} />
        </div>
      </div>`;
  }

  // ════════════════════════════════════════════════════════
  // 工具栏
  // ════════════════════════════════════════════════════════
  function Toolbar(props) {
    var pipelineId = props.pipelineId, onNew = props.onNew, onSave = props.onSave;
    var onExecute = props.onExecute, onValidate = props.onValidate, executing = props.executing;
    return html`
      <div class="toolbar">
        <button onClick=${onNew}>📄 新建</button>
        <button onClick=${onSave}>💾 保存</button>
        <div class="toolbar-sep"></div>
        <button onClick=${onValidate}>🔍 校验</button>
        <button class="primary" onClick=${onExecute} disabled=${executing}>
          ${executing ? '⏳ 执行中...' : '▶ 执行'}
        </button>
        <div style="flex:1;"></div>
        <span style="font-size:12px;color:#999;">
          ${pipelineId ? '流程: ' + pipelineId.substring(0, 8) + '...' : '未保存'}
        </span>
      </div>`;
  }

  // ════════════════════════════════════════════════════════
  // 主应用组件
  // ════════════════════════════════════════════════════════
  function App() {
    var _n = useNodesState([]), nodes = _n[0], setNodes = _n[1], onNodesChange = _n[2];
    var _e = useEdgesState([]), edges = _e[0], setEdges = _e[1], onEdgesChange = _e[2];

    var _pid = useState(null), pipelineId = _pid[0], setPipelineId = _pid[1];
    var _pname = useState('未命名流程'), pipelineName = _pname[0], setPipelineName = _pname[1];
    var _plugs = useState([]), plugins = _plugs[0], setPlugins = _plugs[1];
    var _picker = useState(null), picker = _picker[0], setPicker = _picker[1];
    var _cfg = useState(null), configNode = _cfg[0], setConfigNode = _cfg[1];
    var _logs = useState([]), logLines = _logs[0], setLogLines = _logs[1];
    var _slog = useState(false), showLog = _slog[0], setShowLog = _slog[1];
    var _exec = useState(false), executing = _exec[0], setExecuting = _exec[1];
    var idCounter = useRef(0);
    var reactFlowWrapper = useRef(null);

    // 加载插件列表
    useEffect(function() {
      API.get('/api/plugins').then(function(r) {
        if (r.code === 200) setPlugins(r.data || []);
      }).catch(function() {});
    }, []);

    // 拖放处理
    function onDragOver(e) {
      e.preventDefault();
      e.dataTransfer.dropEffect = 'copy';
    }

    function onDrop(e) {
      e.preventDefault();
      var role = e.dataTransfer.getData('application/etl-role');
      if (!role) return;
      var bounds = reactFlowWrapper.current ? reactFlowWrapper.current.getBoundingClientRect() : { left: 0, top: 0 };
      var position = {
        x: e.clientX - (bounds.left || 0) - 70,
        y: e.clientY - (bounds.top || 0) - 30
      };
      var id = 'node-' + (++idCounter.current);
      var R = {
        SOURCE: { icon: '📦', source: true, target: false },
        PROCESSOR: { icon: '⚙️', source: true, target: true },
        SINK: { icon: '📤', source: false, target: true }
      };
      var rdata = R[role] || { icon: '❓', source: false, target: false };
      setNodes(function(nds) {
        return nds.concat([{
          id: id, type: 'draft', position: position,
          data: { role: role, icon: rdata.icon, source: rdata.source, target: rdata.target, label: role },
          className: 'node-draft'
        }]);
      });
    }

    // 连线
    function onConnect(params) {
      setEdges(function(eds) {
        return addEdge(Object.assign({}, params, { animated: true, style: { stroke: '#555', strokeWidth: 2 } }), eds);
      });
    }

    // 双击节点
    function onNodeDoubleClick(e, node) {
      if (node.data && node.data.role && !node.data.pluginId) {
        setPicker({ role: node.data.role, nodeId: node.id });
      } else if (node.data && node.data.pluginId) {
        setConfigNode(node);
      }
    }

    // 选择插件后定型
    function handlePluginSelect(plugin) {
      if (!picker) return;
      var RICON = { SOURCE: '📦', PROCESSOR: '⚙️', SINK: '📤' };
      var styleMap = { SOURCE: 'node-source', PROCESSOR: 'node-processor', SINK: 'node-sink' };
      setNodes(function(nds) {
        return nds.map(function(n) {
          if (n.id !== picker.nodeId) return n;
          var role = picker.role;
          return Object.assign({}, n, {
            type: 'pinned',
            className: styleMap[role] || 'node-processor',
            data: Object.assign({}, n.data, {
              pluginId: plugin.id,
              label: plugin.displayName || plugin.id,
              icon: RICON[role] || '🔌',
              config: {},
              role: role,
              execStatus: 'PENDING'
            })
          });
        });
      });
      setPicker(null);
    }

    // 新建
    function handleNew() {
      setNodes([]);
      setEdges([]);
      setPipelineId(null);
      setPipelineName('未命名流程');
      idCounter.current = 0;
    }

    // 保存
    function handleSave() {
      var body = {
        pipelineId: pipelineId || undefined,
        name: pipelineName,
        description: '',
        nodes: nodes.map(function(n) {
          return {
            id: n.id,
            pluginId: (n.data && n.data.pluginId) || null,
            displayName: (n.data && n.data.label) || '',
            role: (n.data && n.data.role) || '',
            draft: !(n.data && n.data.pluginId),
            config: (n.data && n.data.config) || {},
            x: n.position.x,
            y: n.position.y
          };
        }),
        edges: edges.map(function(e) {
          return { id: e.id, source: e.source, target: e.target, label: (e.label || '') };
        })
      };

      var req = pipelineId ? API.put('/api/pipelines/' + pipelineId, body) : API.post('/api/pipelines', body);
      req.then(function(r) {
        if (r.code === 200) {
          setPipelineId(r.data.pipelineId);
          setPipelineName(r.data.name || pipelineName);
          toast('保存成功', 'success');
        } else {
          toast(r.message || '保存失败', 'error');
        }
      }).catch(function(e) { toast('保存失败: ' + e.message, 'error'); });
    }

    // 校验
    function handleValidate() {
      if (!pipelineId) { toast('请先保存流程', 'info'); return; }
      API.post('/api/pipelines/' + pipelineId + '/validate').then(function(r) {
        if (r.code === 200) {
          var v = r.data;
          if (v.valid) toast('✅ 校验通过', 'success');
          else toast('❌ ' + (v.errors || []).join('; '), 'error');
        } else toast(r.message, 'error');
      }).catch(function() { toast('校验异常', 'error'); });
    }

    // 执行
    function handleExecute() {
      if (!pipelineId) { toast('请先保存流程', 'info'); return; }
      setLogLines([]);
      setShowLog(true);
      setExecuting(true);

      API.post('/api/pipelines/' + pipelineId + '/execute').then(function(r) {
        if (r.code === 200) {
          var execId = r.data.executionId;
          addLog('INFO', '执行开始: ' + execId);
          // WebSocket（通过查询参数传递 token，因为浏览器 WebSocket API 不支持自定义 Header）
          var proto = location.protocol === 'https:' ? 'wss:' : 'ws:';
          var ws = new WebSocket(proto + '//' + location.host + '/ws/execution/' + execId + '?token=' + encodeURIComponent(getToken()));
          ws.onmessage = function(evt) {
            try {
              var msg = JSON.parse(evt.data);
              addLog(msg.level || 'INFO', msg.message || '', msg.type, msg.status || '');
              if (msg.type === 'nodeStatus') {
                setNodes(function(nds) {
                  return nds.map(function(n) {
                    if (n.id !== msg.nodeId) return n;
                    var cls = (n.className || '') + ' ';
                    if (msg.status === 'RUNNING') cls += 'node-running';
                    else if (msg.status === 'COMPLETED') cls += 'node-success';
                    else if (msg.status === 'FAILED') cls += 'node-failed';
                    return Object.assign({}, n, { className: cls, data: Object.assign({}, n.data, { execStatus: msg.status }) });
                  });
                });
                if (msg.status === 'COMPLETED' || msg.status === 'FAILED') setExecuting(false);
              }
            } catch (ignore) {}
          };
          ws.onclose = function() { setExecuting(false); addLog('INFO', 'WebSocket 已断开'); };
          ws.onerror = function() { setExecuting(false); addLog('ERROR', 'WebSocket 连接失败'); };
        } else {
          toast(r.message, 'error');
          setExecuting(false);
        }
      }).catch(function() { setExecuting(false); toast('执行失败', 'error'); });
    }

    function addLog(level, message, type, status) {
      setLogLines(function(ls) {
        return ls.concat([{ level: level || 'INFO', message: message || '', type: type || 'log', status: status || '', timestamp: new Date().toISOString() }]);
      });
    }

    return html`
      <div>
        <${Toolbar} pipelineId=${pipelineId} onNew=${handleNew} onSave=${handleSave}
          onExecute=${handleExecute} onValidate=${handleValidate} executing=${executing} />

        <div class="main-layout">
          <${ToolboxPanel} />

          <div class="canvas-area" ref=${reactFlowWrapper}>
            <${ReactFlow}
              nodes=${nodes} edges=${edges}
              onNodesChange=${onNodesChange} onEdgesChange=${onEdgesChange}
              onConnect=${onConnect} onNodeDoubleClick=${onNodeDoubleClick}
              onDrop=${onDrop} onDragOver=${onDragOver}
              nodeTypes=${nodeTypes}
              fitView>
              <${Controls} />
              <${Background} gap=${16} color="#ddd" />
              <${MiniMap}
                nodeColor=${function(n) {
                  if (n.className && n.className.indexOf('node-source') !== -1) return '#4CAF50';
                  if (n.className && n.className.indexOf('node-processor') !== -1) return '#2196F3';
                  if (n.className && n.className.indexOf('node-sink') !== -1) return '#F44336';
                  return '#999';
                }} />
            </${ReactFlow}>
          </div>
        </div>

        ${picker ? html`<${PluginPicker} role=${picker.role}
          onSelect=${handlePluginSelect}
          onClose=${function() { setPicker(null); }} />` : ''}

        ${configNode ? html`<${ConfigPanel} node=${configNode} plugins=${plugins}
          onChange=${function(updated) {
            var node = configNode;
            setNodes(function(nds) { return nds.map(function(n) { return n.id === updated.id ? updated : n; }); });
            setConfigNode(null);
          }}
          onClose=${function() { setConfigNode(null); }} />` : ''}

        <${LogPanel} visible=${showLog} lines=${logLines}
          onClear=${function() { setLogLines([]); }}
          onClose=${function() { setShowLog(false); }} />

        <div id="toast" class="toast"></div>
      </div>`;
  }

  // ════════════════════════════════════════════════════════
  // 启动
  // ════════════════════════════════════════════════════════
  function init() {
    var container = document.getElementById('root');
    if (!container) return;
    var root = createRoot(container);
    root.render(html`<${ReactFlowProvider}><${App} /></${ReactFlowProvider}>`);
  }

  // 等待 DOM 就绪
  if (document.readyState === 'loading') {
    document.addEventListener('DOMContentLoaded', init);
  } else {
    init();
  }
})();
