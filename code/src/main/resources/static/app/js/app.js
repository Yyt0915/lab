/* app.js —— 前端交互逻辑（原生 JS，hash 路由）
 * 覆盖模块：M1 登录注册、M2 故事浏览/后台维护、M3 题库关卡、M7 用户管理。
 * 注意：后端未开放的接口（章节/关卡详情、知识点 CRUD、史料 CRUD、发布下架独立端点）
 * 本页面不调用，编辑弹窗直接用列表行已有数据回显。
 */

// ---------- 字典 ----------
const ROLES = [
  { roleId: 1, roleName: '游客' },
  { roleId: 2, roleName: '玩家' },
  { roleId: 3, roleName: '内容管理员' },
  { roleId: 4, roleName: '系统管理员' }
];
const USER_STATUS = { 0: '正常', 1: '禁用', 2: '注销' };
const Q_TYPE = { 1: '单选', 2: '多选', 3: '判断' };
const Q_STATUS = { 0: '待发布', 1: '已启用', 2: '已下架', 9: '已删除' };
const LEVEL_STATUS = { 0: '草稿', 1: '已发布', 2: '已下架' };

const $view = document.getElementById('view');
const $nav = document.getElementById('nav');

// ---------- 工具 ----------
function esc(v) {
  return String(v == null ? '' : v).replace(/[&<>"']/g, c => ({
    '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;'
  }[c]));
}

function toast(msg, isErr) {
  const t = document.getElementById('toast');
  t.textContent = msg;
  t.className = 'toast' + (isErr ? ' err' : '');
  t.hidden = false;
  setTimeout(() => { t.hidden = true; }, 2200);
}

function fmtTime(v) { return v ? String(v).replace('T', ' ').slice(0, 16) : '—'; }

function hasPerm(code) {
  const u = API.user();
  return u && Array.isArray(u.permissions) && u.permissions.includes(code);
}

// ---------- 弹窗 ----------
function openModal(html) {
  closeModal();
  const mask = document.createElement('div');
  mask.className = 'modal-mask';
  mask.id = 'modal-mask';
  mask.innerHTML = '<div class="modal">' + html + '</div>';
  mask.addEventListener('click', e => { if (e.target === mask) closeModal(); });
  document.body.appendChild(mask);
  return mask.querySelector('.modal');
}
function closeModal() {
  const m = document.getElementById('modal-mask');
  if (m) m.remove();
}

// ---------- 顶部导航 ----------
function renderNav() {
  const u = API.user();
  let html = '';
  if (!u) {
    html = '<a href="#/login">登录</a><a href="#/register">注册</a>';
  } else {
    html += '<a href="#/stories">故事浏览</a>';
    if (hasPerm('level:play')) html += '<a href="#/levels">闯关地图</a>';
    if (hasPerm('report:self')) html += '<a href="#/reports">学习报告</a>';
    html += '<a href="#/leaderboard">排行榜</a>';
    if (hasPerm('user:manage')) html += '<a href="#/admin/users">用户管理</a>';
    if (hasPerm('story:manage')) html += '<a href="#/admin/stories">故事管理</a>';
    if (hasPerm('story:manage')) html += '<a href="#/admin/chapters">章节管理</a>';
    if (hasPerm('question:manage')) html += '<a href="#/admin/questions">题库管理</a>';
    if (hasPerm('level:manage')) html += '<a href="#/admin/levels">关卡管理</a>';
    if (hasPerm('story:manage')) html += '<a href="#/admin/assets">素材管理</a>';
    html += '<a href="#/profile" title="个人资料">' + esc(u.nickname || u.username) + '</a>';
    html += '<a href="javascript:;" id="btn-logout">退出</a>';
  }
  $nav.innerHTML = html;

  const logout = document.getElementById('btn-logout');
  if (logout) logout.addEventListener('click', async () => {
    try { await API.logout(); } catch (e) { /* 本地清会话即可 */ }
    API.clearSession();
    location.hash = '#/login';
    renderNav();
  });

  // 高亮当前菜单
  const hash = location.hash;
  $nav.querySelectorAll('a').forEach(a => {
    if (a.getAttribute('href') === hash) a.classList.add('active');
  });
}

// ---------- 路由 ----------
function route() {
  const hash = location.hash || '#/login';
  const u = API.user();

  if (!u && hash !== '#/login' && hash !== '#/register') {
    location.hash = '#/login';
    return;
  }
  renderNav();

  if (hash === '#/login') return loginView();
  if (hash === '#/register') return registerView();
  if (hash === '#/profile') return profileView();
  if (hash === '#/stories') return storiesView();
  if (hash.startsWith('#/story/')) return storyDetailView(hash.split('/')[2]);

  // M4 闯关 / M5 报告排行
  if (hash === '#/levels') return levelsView();
  if (hash.startsWith('#/chapter/')) return chapterLevelsView(hash.split('/')[2]);
  if (hash.startsWith('#/play/')) return playView(hash.split('/')[2]);
  if (hash.startsWith('#/result/')) return resultView(hash.split('/')[2]);
  if (hash === '#/reports') return reportsView();
  if (hash === '#/leaderboard') return leaderboardView();
  if (hash === '#/attempts') return myAttemptsView();

  // 后台模块：按权限拦截
  if (hash === '#/admin/users' && hasPerm('user:manage')) return adminUsersView();
  if (hash === '#/admin/stories' && hasPerm('story:manage')) return adminStoriesView();
  if (hash === '#/admin/chapters' && hasPerm('story:manage')) return adminChaptersView();
  if (hash === '#/admin/questions' && hasPerm('question:manage')) return adminQuestionsView();
  if (hash === '#/admin/levels' && hasPerm('level:manage')) return adminLevelsView();
  if (hash === '#/admin/assets' && hasPerm('story:manage')) return adminAssetsView();

  $view.innerHTML = '<div class="card empty">没有访问权限或页面不存在</div>';
}

// ========== 视图：登录 ==========
function loginView() {
  $view.innerHTML =
    '<div class="grid" style="max-width:380px;margin:40px auto;">' +
    '<div class="card"><h2>登录</h2>' +
    '<form id="f-login">' +
    '<div class="field"><label>用户名</label><input name="username" required></div>' +
    '<div class="field"><label>密码</label><input name="password" type="password" required></div>' +
    '<div class="actions"><button class="btn" type="submit">登录</button>' +
    '<a class="btn secondary" href="#/register">注册账号</a></div>' +
    '</form></div></div>';

  document.getElementById('f-login').addEventListener('submit', async e => {
    e.preventDefault();
    const f = new FormData(e.target);
    try {
      const data = await API.login({ username: f.get('username'), password: f.get('password') });
      API.setSession(data.token, data.user);
      toast('登录成功');
      location.hash = '#/stories';
    } catch (err) { toast(err.message, true); }
  });
}

// ========== 视图：注册 ==========
function registerView() {
  $view.innerHTML =
    '<div class="grid" style="max-width:380px;margin:40px auto;">' +
    '<div class="card"><h2>注册</h2>' +
    '<form id="f-reg">' +
    '<div class="field"><label>用户名</label><input name="username" required></div>' +
    '<div class="field"><label>昵称</label><input name="nickname"></div>' +
    '<div class="field"><label>密码（至少 8 位）</label><input name="password" type="password" required></div>' +
    '<div class="field"><label>班级 ID（可空）</label><input name="classId" type="number"></div>' +
    '<div class="actions"><button class="btn" type="submit">注册并登录</button>' +
    '<a class="btn secondary" href="#/login">返回登录</a></div>' +
    '</form></div></div>';

  document.getElementById('f-reg').addEventListener('submit', async e => {
    e.preventDefault();
    const f = new FormData(e.target);
    const body = {
      username: f.get('username'),
      password: f.get('password'),
      nickname: f.get('nickname'),
      classId: f.get('classId') ? Number(f.get('classId')) : null
    };
    try {
      const data = await API.register(body);
      API.setSession(data.token, data.user);
      toast('注册成功');
      location.hash = '#/stories';
    } catch (err) { toast(err.message, true); }
  });
}

// ========== 视图：个人资料 ==========
async function profileView() {
  $view.innerHTML = '<div class="grid" style="max-width:420px;margin:40px auto;"><div class="card"><h2>个人资料</h2><div id="profile-body">加载中…</div></div></div>';
  let me;
  try {
    me = await API.me();
  } catch (err) {
    $view.innerHTML = '<div class="card empty">加载失败：' + esc(err.message) + '</div>';
    return;
  }
  document.getElementById('profile-body').innerHTML =
    '<div class="field"><label>用户名</label><input value="' + esc(me.username) + '" disabled></div>' +
    '<form id="f-profile">' +
    '<div class="field"><label>昵称</label><input name="nickname" value="' + esc(me.nickname || '') + '" maxlength="30"></div>' +
    '<div class="field"><label>头像编号</label><input value="' + (me.avatarAssetId || '未设置') + '" disabled></div>' +
    '<div class="actions"><button class="btn" type="submit">保存</button>' +
    '<a class="btn secondary" href="#/stories">返回</a></div>' +
    '</form>';
  document.getElementById('f-profile').addEventListener('submit', async e => {
    e.preventDefault();
    const f = new FormData(e.target);
    try {
      await API.profileUpdate(String(f.get('nickname') || '').trim());
      const fresh = await API.me();
      const cur = API.user() || {};
      API.setSession(API.token(), Object.assign(cur, { nickname: fresh.nickname, avatarAssetId: fresh.avatarAssetId }));
      toast('资料已保存');
      renderNav();
      location.hash = '#/stories';
    } catch (err) { toast(err.message, true); }
  });
}

// ========== 视图：故事列表 ==========
async function storiesView() {
  $view.innerHTML = '<div class="empty">加载中…</div>';
  try {
    const data = await API.stories(1, 20);
    const list = data.list || [];
    if (!list.length) { $view.innerHTML = '<div class="card empty">暂无已发布故事</div>'; return; }
    $view.innerHTML = '<div class="grid cards">' + list.map(s =>
      '<div class="card story-card" data-id="' + s.storyId + '">' +
      '<div class="cover">' + (s.coverUrl ? '<img src="' + esc(s.coverUrl) + '" alt="封面">' : '<span class="muted">封面</span>') + '</div>' +
      '<h3>' + esc(s.title) + '</h3><p>' + esc(s.summary) + '</p>' +
      '<p class="meta">章节 ' + (s.chapterCount || 0) + ' · 进度 ' + (s.progressPercent || 0) + '%</p>' +
      '</div>').join('') + '</div>';

    $view.querySelectorAll('.story-card').forEach(c => {
      c.addEventListener('click', () => { location.hash = '#/story/' + c.dataset.id; });
    });
  } catch (err) { $view.innerHTML = '<div class="card empty">' + esc(err.message) + '</div>'; }
}

// ========== 视图：故事详情 ==========
async function storyDetailView(id) {
  $view.innerHTML = '<div class="empty">加载中…</div>';
  try {
    const d = await API.storyDetail(id);
    const chapters = (d.chapters || []).map(c => {
      const head = c.unlocked
        ? '<a href="#/chapter/' + c.chapterId + '">第 ' + esc(c.sortNo) + ' 章 · ' + esc(c.title) + '</a>'
        : '<span class="locked-text">第 ' + esc(c.sortNo) + ' 章 · ' + esc(c.title) + '</span>';
      return '<div class="chapter-item' + (c.unlocked ? '' : ' locked') + '">' +
      '<h3>' + head + '</h3>' +
      '<div class="meta">关卡 ' + (c.levelCount || 0) + ' · 已通过 ' + (c.passedLevelCount || 0) +
      (c.unlocked ? '' : ' · 未解锁') + '</div></div>';
    }).join('');

    $view.innerHTML =
      '<div class="card"><h2>' + esc(d.title) + '</h2>' +
      '<p class="muted">' + esc(d.subtitle || '') + ' · ' + esc(d.era || '') + '</p>' +
      '<p>' + esc(d.summary) + '</p></div>' +
      '<div class="chapter-list">' + chapters + '</div>' +
      '<div class="actions"><a class="btn secondary" href="#/stories">返回列表</a></div>';
  } catch (err) { $view.innerHTML = '<div class="card empty">' + esc(err.message) + '</div>'; }
}

// ========== 视图：后台用户管理 ==========
async function adminUsersView() {
  $view.innerHTML = '<div class="empty">加载中…</div>';
  try {
    const data = await API.adminUsers({ page: 1, size: 50 });
    const list = data.list || [];
    const rows = list.map(u =>
      '<tr><td>' + u.userId + '</td><td>' + esc(u.username) + '</td><td>' + esc(u.nickname) + '</td>' +
      '<td>' + esc(u.realName || '—') + '</td><td>' + esc(u.className || '—') + '</td>' +
      '<td><span class="badge ' + (u.status === 0 ? 'ok' : 'bad') + '">' + esc(USER_STATUS[u.status] || u.status) + '</span></td>' +
      '<td>' + fmtTime(u.lastLoginAt) + '</td>' +
      '<td><button class="btn small secondary" data-act="status" data-id="' + u.userId + '">状态</button>' +
      '<button class="btn small secondary" data-act="roles" data-id="' + u.userId + '">角色</button>' +
      '<button class="btn small secondary" data-act="pwd" data-id="' + u.userId + '">重置密码</button></td></tr>').join('');

    $view.innerHTML =
      '<div class="card"><h2>用户管理</h2>' +
      '<div class="table-wrap"><table>' +
      '<colgroup><col style="width:8%"><col style="width:16%"><col style="width:14%"><col style="width:12%"><col style="width:16%"><col style="width:12%"><col style="width:16%"><col style="width:22%"></colgroup>' +
      '<thead><tr><th>ID</th><th>用户名</th><th>昵称</th><th>姓名</th><th>班级</th><th>状态</th><th>最近登录</th><th>操作</th></tr></thead>' +
      '<tbody>' + (rows || '<tr><td colspan="8" class="empty">暂无用户</td></tr>') + '</tbody></table></div></div>';

    $view.querySelectorAll('button[data-act]').forEach(b => {
      b.addEventListener('click', () => userAction(b.dataset.act, Number(b.dataset.id)));
    });
  } catch (err) { $view.innerHTML = '<div class="card empty">' + esc(err.message) + '</div>'; }
}

function userAction(act, id) {
  if (act === 'status') {
    const m = openModal('<h2>调整账号状态</h2>' +
      '<form id="m-form"><div class="field"><label>状态</label><select name="status">' +
      '<option value="0">正常</option><option value="1">禁用</option><option value="2">注销</option>' +
      '</select></div><div class="actions"><button type="button" class="btn secondary" data-x>取消</button>' +
      '<button type="submit" class="btn">保存</button></div></form>');
    m.querySelector('[data-x]').onclick = closeModal;
    m.querySelector('form').onsubmit = async e => {
      e.preventDefault();
      try { await API.adminUserStatus(id, Number(new FormData(e.target).get('status'))); toast('已保存'); closeModal(); adminUsersView(); }
      catch (err) { toast(err.message, true); }
    };
  }

  if (act === 'roles') {
    const boxes = ROLES.map(r =>
      '<label class="option-row"><input type="checkbox" name="roleIds" value="' + r.roleId + '"> ' + esc(r.roleName) + '</label>').join('');
    const m = openModal('<h2>分配角色</h2><form id="m-form">' + boxes +
      '<div class="actions"><button type="button" class="btn secondary" data-x>取消</button>' +
      '<button type="submit" class="btn">保存</button></div></form>');
    m.querySelector('[data-x]').onclick = closeModal;
    m.querySelector('form').onsubmit = async e => {
      e.preventDefault();
      const ids = [...e.target.querySelectorAll('input[name=roleIds]:checked')].map(i => Number(i.value));
      if (!ids.length) { toast('至少选择一个角色', true); return; }
      try { await API.adminUserRoles(id, ids); toast('已保存'); closeModal(); adminUsersView(); }
      catch (err) { toast(err.message, true); }
    };
  }

  if (act === 'pwd') {
    const m = openModal('<h2>重置密码</h2>' +
      '<form id="m-form"><div class="field"><label>新密码（至少 8 位）</label><input name="newPassword" type="password" required></div>' +
      '<div class="actions"><button type="button" class="btn secondary" data-x>取消</button>' +
      '<button type="submit" class="btn">保存</button></div></form>');
    m.querySelector('[data-x]').onclick = closeModal;
    m.querySelector('form').onsubmit = async e => {
      e.preventDefault();
      try { await API.adminUserResetPwd(id, new FormData(e.target).get('newPassword')); toast('密码已重置'); closeModal(); }
      catch (err) { toast(err.message, true); }
    };
  }
}

// ========== 视图：后台故事管理 ==========
async function adminStoriesView() {
  $view.innerHTML = '<div class="empty">加载中…</div>';
  try {
    const data = await API.adminStories({ page: 1, size: 50 });
    const list = data.list || [];
    const rows = list.map(s =>
      '<tr><td>' + s.storyId + '</td><td>' + esc(s.title) + '</td><td>' + esc(s.subtitle || '') + '</td><td>' + esc(s.summary) + '</td>' +
      '<td>' + esc(s.era || '') + '</td><td>' + (s.sortNo || 0) + '</td><td>v' + (s.version || 1) + '</td>' +
      '<td><button class="btn small secondary" data-act="edit" data-id="' + s.storyId + '" data-title="' + esc(s.title) + '" data-subtitle="' + esc(s.subtitle || '') + '" data-summary="' + esc(s.summary) + '" data-era="' + esc(s.era || '') + '" data-sort="' + (s.sortNo || 0) + '" data-version="' + (s.version || 1) + '">编辑</button> ' +
      '<button class="btn small danger" data-act="del" data-id="' + s.storyId + '">删除</button></td></tr>').join('');

    $view.innerHTML =
      '<div class="card"><h2>故事管理</h2><div class="actions" style="margin-bottom:12px">' +
      '<button class="btn" id="story-new">新增故事</button></div>' +
      '<div class="table-wrap"><table>' +
      '<colgroup><col style="width:7%"><col style="width:16%"><col style="width:14%"><col style="width:24%"><col style="width:12%"><col style="width:7%"><col style="width:8%"><col style="width:22%"></colgroup>' +
      '<thead><tr><th>ID</th><th>标题</th><th>副标题</th><th>简介</th><th>年代</th><th>排序</th><th>版本</th><th>操作</th></tr></thead>' +
      '<tbody>' + (rows || '<tr><td colspan="8" class="empty">暂无故事</td></tr>') + '</tbody></table></div></div>';

    document.getElementById('story-new').onclick = () => storyForm(null);
    $view.querySelectorAll('button[data-act]').forEach(b => {
      b.onclick = () => {
        if (b.dataset.act === 'del') {
          if (confirm('确认删除该故事？')) API.adminStoryDelete(Number(b.dataset.id)).then(() => { toast('已删除'); adminStoriesView(); }).catch(e => toast(e.message, true));
        } else {
          storyForm({
            storyId: Number(b.dataset.id), title: b.dataset.title, subtitle: b.dataset.subtitle,
            summary: b.dataset.summary, era: b.dataset.era, sortNo: Number(b.dataset.sort) || 0,
            version: Number(b.dataset.version) || 1
          });
        }
      };
    });
  } catch (err) { $view.innerHTML = '<div class="card empty">' + esc(err.message) + '</div>'; }
}

function storyForm(row) {
  const m = openModal('<h2>' + (row ? '编辑故事' : '新增故事') + '</h2>' +
    '<form id="m-form">' +
    '<div class="field"><label>标题</label><input name="title" required value="' + esc(row ? row.title : '') + '"></div>' +
    '<div class="field"><label>副标题</label><input name="subtitle" value="' + esc(row ? (row.subtitle || '') : '') + '"></div>' +
    '<div class="field"><label>简介</label><textarea name="summary" rows="3">' + esc(row ? row.summary : '') + '</textarea></div>' +
    '<div class="field"><label>年代</label><input name="era" placeholder="如 1919—1949" value="' + esc(row ? (row.era || '') : '') + '"></div>' +
    '<div class="field"><label>排序号</label><input name="sortNo" type="number" value="' + (row ? (row.sortNo || 0) : 0) + '"></div>' +
    (row ? '<input type="hidden" name="version" value="' + row.version + '">' : '') +
    '<div class="actions"><button type="button" class="btn secondary" data-x>取消</button>' +
    '<button type="submit" class="btn">保存</button></div></form>');

  m.querySelector('[data-x]').onclick = closeModal;
  m.querySelector('form').onsubmit = async e => {
    e.preventDefault();
    const f = new FormData(e.target);
    const body = {
      title: f.get('title'), subtitle: f.get('subtitle'), summary: f.get('summary'),
      era: f.get('era'), sortNo: Number(f.get('sortNo') || 0)
    };
    if (row) { body.version = Number(f.get('version')); }
    try {
      if (row) { await API.adminStoryUpdate(row.storyId, body); } else { await API.adminStoryCreate(body); }
      toast('已保存'); closeModal(); adminStoriesView();
    } catch (err) { toast(err.message, true); }
  };
}

// ========== 视图：后台章节管理 ==========
async function adminChaptersView() {
  $view.innerHTML = '<div class="empty">加载中…</div>';
  try {
    const list = await API.adminChapters();
    const rows = (list || []).map(c =>
      '<tr><td>' + c.chapterId + '</td><td>' + c.storyId + '</td><td>' + esc(c.title) + '</td>' +
      '<td>' + esc(c.summary || '—') + '</td><td>' + (c.sortNo || 0) + '</td>' +
      '<td><span class="badge ' + (c.status === 1 ? 'ok' : 'off') + '">' + esc(c.status) + '</span></td>' +
      '<td><button class="btn small secondary" data-act="edit" data-id="' + c.chapterId + '">编辑</button>' +
      '<button class="btn small danger" data-act="del" data-id="' + c.chapterId + '">删除</button></td></tr>').join('');

    $view.innerHTML =
      '<div class="card"><h2>章节管理</h2><div class="actions" style="margin-bottom:12px">' +
      '<button class="btn" id="ch-new">新增章节</button></div>' +
      '<div class="table-wrap"><table>' +
      '<colgroup><col style="width:8%"><col style="width:10%"><col style="width:24%"><col style="width:30%"><col style="width:10%"><col style="width:10%"><col style="width:18%"></colgroup>' +
      '<thead><tr><th>ID</th><th>故事ID</th><th>标题</th><th>简介</th><th>排序</th><th>状态</th><th>操作</th></tr></thead>' +
      '<tbody>' + (rows || '<tr><td colspan="7" class="empty">暂无章节</td></tr>') + '</tbody></table></div></div>';

    document.getElementById('ch-new').onclick = () => chapterForm(null);
    $view.querySelectorAll('button[data-act]').forEach(b => {
      b.onclick = () => {
        if (b.dataset.act === 'del') {
          if (confirm('确认删除该章节？')) API.adminChapterDelete(Number(b.dataset.id)).then(() => { toast('已删除'); adminChaptersView(); }).catch(e => toast(e.message, true));
        } else {
          const row = (list || []).find(x => x.chapterId === Number(b.dataset.id));
          chapterForm(row);
        }
      };
    });
  } catch (err) { $view.innerHTML = '<div class="card empty">' + esc(err.message) + '</div>'; }
}

function chapterForm(row) {
  const m = openModal('<h2>' + (row ? '编辑章节' : '新增章节') + '</h2>' +
    '<form id="m-form">' +
    '<div class="field"><label>所属故事 ID</label><input name="storyId" type="number" required value="' + esc(row ? row.storyId : 1) + '"></div>' +
    '<div class="field"><label>标题</label><input name="title" required value="' + esc(row ? row.title : '') + '"></div>' +
    '<div class="field"><label>简介</label><textarea name="summary" rows="3">' + esc(row ? (row.summary || '') : '') + '</textarea></div>' +
    '<div class="field"><label>解锁方式（0 自动 / 1 手动）</label><input name="unlockMode" type="number" value="' + esc(row ? (row.unlockMode || 0) : 0) + '"></div>' +
    '<div class="field"><label>排序号</label><input name="sortNo" type="number" value="' + esc(row ? (row.sortNo || 0) : 0) + '"></div>' +
    (row ? '<input type="hidden" name="version" value="' + (row.version || 1) + '">' : '') +
    '<div class="actions"><button type="button" class="btn secondary" data-x>取消</button>' +
    '<button type="submit" class="btn">保存</button></div></form>');

  m.querySelector('[data-x]').onclick = closeModal;
  m.querySelector('form').onsubmit = async e => {
    e.preventDefault();
    const f = new FormData(e.target);
    const body = {
      storyId: Number(f.get('storyId')), title: f.get('title'), summary: f.get('summary'),
      unlockMode: Number(f.get('unlockMode')), sortNo: Number(f.get('sortNo') || 0)
    };
    if (row) body.version = Number(f.get('version'));
    try {
      if (row) { await API.adminChapterUpdate(row.chapterId, body); } else { await API.adminChapterCreate(body); }
      toast('已保存'); closeModal(); adminChaptersView();
    } catch (err) { toast(err.message, true); }
  };
}

// ========== 视图：题库管理 ==========
async function adminQuestionsView() {
  $view.innerHTML = '<div class="empty">加载中…</div>';
  try {
    const data = await API.adminQuestions({ page: 1, size: 50 });
    const list = data.list || [];
    const rows = list.map(q =>
      '<tr><td>' + q.questionId + '</td><td>' + esc(Q_TYPE[q.questionType] || q.questionType) + '</td>' +
      '<td>' + esc(q.stem) + '</td><td>' + esc(q.difficulty) + '</td>' +
      '<td><span class="badge ' + (q.status === 1 ? 'ok' : 'off') + '">' + esc(Q_STATUS[q.status] || q.status) + '</span></td>' +
      '<td>v' + (q.version || 1) + '</td>' +
      '<td><button class="btn small secondary" data-id="' + q.questionId + '">详情</button></td></tr>').join('');

    $view.innerHTML =
      '<div class="card"><h2>题库管理</h2>' +
      '<div class="table-wrap"><table>' +
      '<colgroup><col style="width:8%"><col style="width:10%"><col style="width:40%"><col style="width:10%"><col style="width:12%"><col style="width:10%"><col style="width:10%"></colgroup>' +
      '<thead><tr><th>ID</th><th>题型</th><th>题干</th><th>难度</th><th>状态</th><th>版本</th><th>操作</th></tr></thead>' +
      '<tbody>' + (rows || '<tr><td colspan="7" class="empty">暂无题目</td></tr>') + '</tbody></table></div></div>';

    $view.querySelectorAll('button[data-id]').forEach(b => {
      b.onclick = () => questionDetail(Number(b.dataset.id));
    });
  } catch (err) { $view.innerHTML = '<div class="card empty">' + esc(err.message) + '</div>'; }
}

async function questionDetail(id) {
  try {
    const q = await API.adminQuestionDetail(id);
    const opts = (q.options || []).map(o =>
      '<div class="option-row"><strong>' + esc(o.optionKey) + '</strong> ' + esc(o.content) +
      (o.isCorrect === 1 ? ' <span class="badge ok">正确</span>' : '') + '</div>').join('');
    const kps = (q.knowledgeIds || []).join('、') || '—';
    const srcs = (q.sources || []).map(s => esc(s.sourceId) + '（' + esc(s.quote || '') + '）').join('；') || '—';

    const m = openModal('<h2>题目详情 #' + q.questionId + '</h2>' +
      '<div class="detail-block"><div class="k">题干</div>' + esc(q.stem) + '</div>' +
      '<div class="detail-block"><div class="k">解析</div>' + esc(q.analysis || '—') + '</div>' +
      '<div class="detail-block"><div class="k">选项</div>' + opts + '</div>' +
      '<div class="detail-block"><div class="k">知识点</div>' + esc(kps) + '</div>' +
      '<div class="detail-block"><div class="k">史料引用</div>' + srcs + '</div>' +
      '<div class="actions"><button type="button" class="btn secondary" data-x>关闭</button></div>');
    m.querySelector('[data-x]').onclick = closeModal;
  } catch (err) { toast(err.message, true); }
}

// ========== 视图：关卡管理 ==========
async function adminLevelsView() {
  $view.innerHTML = '<div class="empty">加载中…</div>';
  try {
    const list = await API.adminLevels();
    const rows = (list || []).map(l =>
      '<tr><td>' + l.levelId + '</td><td>' + l.chapterId + '</td><td>' + esc(l.title) + '</td>' +
      '<td>' + (l.questionCount || 0) + '</td><td>' + (l.timeLimitSec || 0) + ' 秒</td>' +
      '<td>' + esc(l.passScore) + '</td>' +
      '<td><span class="badge ' + (l.status === 1 ? 'ok' : 'off') + '">' + esc(LEVEL_STATUS[l.status] || l.status) + '</span></td>' +
      '<td>v' + (l.version || 1) + '</td></tr>').join('');

    $view.innerHTML =
      '<div class="card"><h2>关卡管理</h2>' +
      '<div class="table-wrap"><table>' +
      '<colgroup><col style="width:8%"><col style="width:10%"><col style="width:26%"><col style="width:10%"><col style="width:14%"><col style="width:12%"><col style="width:12%"><col style="width:8%"></colgroup>' +
      '<thead><tr><th>ID</th><th>章节</th><th>标题</th><th>题数</th><th>时限</th><th>通关线</th><th>状态</th><th>版本</th></tr></thead>' +
      '<tbody>' + (rows || '<tr><td colspan="8" class="empty">暂无关卡</td></tr>') + '</tbody></table></div></div>';
  } catch (err) { $view.innerHTML = '<div class="card empty">' + esc(err.message) + '</div>'; }
}

// ========== 视图：素材管理 ==========
async function adminAssetsView() {
  $view.innerHTML = '<div class="empty">加载中…</div>';
  try {
    const data = await API.adminAssets({ page: 1, size: 50 });
    const list = data.list || [];
    const rows = list.map(a =>
      '<tr><td>' + a.assetId + '</td><td>' + esc(a.fileName) + '</td><td>' + esc(a.mimeType || '—') + '</td>' +
      '<td>' + Math.round((a.fileSize || 0) / 1024) + ' KB</td>' +
      '<td><a href="' + esc(a.fileUrl) + '" target="_blank">查看</a></td></tr>').join('');

    $view.innerHTML =
      '<div class="card"><h2>素材上传</h2><form id="f-asset">' +
      '<div class="field"><label>选择文件（图片，≤5MB）</label><input type="file" name="file" accept="image/*" required></div>' +
      '<div class="field"><label>素材类型（1 图片 / 2 音频）</label><input name="assetType" type="number" value="1"></div>' +
      '<div class="field"><label>版权说明（可空）</label><input name="copyrightNote"></div>' +
      '<div class="actions"><button class="btn" type="submit">上传</button></div></form></div>' +
      '<div class="card"><h2>素材列表</h2>' +
      '<div class="table-wrap"><table>' +
      '<colgroup><col style="width:10%"><col style="width:34%"><col style="width:22%"><col style="width:16%"><col style="width:18%"></colgroup>' +
      '<thead><tr><th>ID</th><th>文件名</th><th>类型</th><th>大小</th><th>链接</th></tr></thead>' +
      '<tbody>' + (rows || '<tr><td colspan="5" class="empty">暂无素材</td></tr>') + '</tbody></table></div></div>';

    document.getElementById('f-asset').onsubmit = async e => {
      e.preventDefault();
      const fd = new FormData(e.target);
      try { await API.adminAssetUpload(fd); toast('上传成功'); adminAssetsView(); }
      catch (err) { toast(err.message, true); }
    };
  } catch (err) { $view.innerHTML = '<div class="card empty">' + esc(err.message) + '</div>'; }
}

// ========== 视图：关卡地图（全部 / 按章节） ==========
async function levelsView() {
  $view.innerHTML = '<div class="empty">加载中…</div>';
  try {
    const levels = await API.levels();
    renderLevelCards(levels);
  } catch (err) { $view.innerHTML = '<div class="card empty">' + esc(err.message) + '</div>'; }
}

async function chapterLevelsView(chapterId) {
  $view.innerHTML = '<div class="empty">加载中…</div>';
  try {
    const levels = await API.chapterLevels(chapterId);
    renderLevelCards(levels);
  } catch (err) { $view.innerHTML = '<div class="card empty">' + esc(err.message) + '</div>'; }
}

function renderLevelCards(levels) {
    if (!levels || !levels.length) { $view.innerHTML = '<div class="card empty">暂无关卡</div>'; return; }
    const cards = levels.map(l => {
      const unlocked = l.unlocked !== false;
      const btn = unlocked
        ? '<button class="btn" data-level="' + l.levelId + '">开始挑战</button>'
        : '<button class="btn secondary" disabled>未解锁</button>';
      return '<div class="card level-card' + (unlocked ? '' : ' locked') + '">' +
      '<h3>' + esc(l.title) + '</h3>' +
      '<p>' + esc(l.intro || '') + '</p>' +
      '<p class="meta">题数 ' + (l.questionCount || 0) + ' · 时限 ' + (l.timeLimitSec || 0) + ' 秒 · 通关线 ' + esc(l.passScore) + '</p>' +
      '<p class="meta">最佳 ' + (l.bestScore || 0) + ' 分 · ' + '★'.repeat(l.bestStars || 0) + '</p>' +
      btn + '</div>';
    }).join('');
    $view.innerHTML = '<div class="grid cards">' + cards + '</div>';
    $view.querySelectorAll('button[data-level]').forEach(b => {
      b.onclick = async () => {
        try {
          const d = await API.startLevel(Number(b.dataset.level));
          sessionStorage.setItem('rsp_attempt', JSON.stringify(d));
          location.hash = '#/play/' + d.attemptId;
        } catch (err) { toast(err.message, true); }
      };
    });
}

// ========== 视图：答题页 ==========
function playView(attemptId) {
  let attempt = null;
  try { attempt = JSON.parse(sessionStorage.getItem('rsp_attempt') || 'null'); } catch (e) {}
  if (!attempt || String(attempt.attemptId) !== String(attemptId)) {
    $view.innerHTML = '<div class="card empty">答题会话已失效，请重新开始挑战。' +
      '<div class="actions"><a class="btn secondary" href="#/levels">返回地图</a></div></div>';
    return;
  }
  const qs = attempt.questions || [];
  $view.innerHTML =
    '<div class="card"><h2>答题中</h2>' +
    '<p class="meta">时限 ' + (attempt.timeLimitSec || 0) + ' 秒 · 今日第 ' + (attempt.attemptNoToday || 1) + ' 次</p>' +
    qs.map(q =>
      '<div class="detail-block" data-qid="' + q.questionId + '">' +
      '<div class="k">' + esc(q.seq) + '. ' + esc(q.stem) + '</div>' +
      (q.options || []).map(o =>
        '<label class="option-row"><input type="checkbox" name="q' + q.questionId + '" value="' + esc(o.optionKey) + '"> ' +
        esc(o.optionKey) + '. ' + esc(o.content) + '</label>').join('') +
      '</div>').join('') +
    '<div class="actions" style="margin-top:16px">' +
    '<button class="btn secondary" id="btn-draft">保存草稿</button>' +
    '<button class="btn" id="btn-submit">提交答卷</button>' +
    '</div></div>';

  async function collectAnswers() {
    const answers = [];
    qs.forEach(q => {
      const sel = [...document.querySelectorAll('input[name=q' + q.questionId + ']:checked')].map(i => i.value);
      answers.push({ questionId: q.questionId, selected: sel });
    });
    return answers;
  }
  document.getElementById('btn-draft').onclick = async () => {
    try { await API.saveAnswers(attemptId, await collectAnswers()); toast('草稿已保存'); }
    catch (err) { toast(err.message, true); }
  };
  document.getElementById('btn-submit').onclick = async () => {
    try {
      await API.saveAnswers(attemptId, await collectAnswers());
      await API.submitAttempt(attemptId);
      sessionStorage.removeItem('rsp_attempt');
      location.hash = '#/result/' + attemptId;
    } catch (err) { toast(err.message, true); }
  };
}

// ========== 视图：结果页 ==========
async function resultView(attemptId) {
  $view.innerHTML = '<div class="empty">加载中…</div>';
  try {
    const d = await API.attemptResult(attemptId);
    const qs = (d.questions || []).map(q =>
      '<div class="detail-block">' +
      '<div class="k">' + esc(q.seq) + '. ' + esc(q.stem) + '</div>' +
      '<div>你的答案：' + esc((q.selected || []).join('、') || '未作答') + '</div>' +
      '<div>正确答案：' + esc((q.correctAnswer || []).join('、')) + '</div>' +
      '<div>得分：' + esc(q.scoreGot) + '</div>' +
      (q.analysis ? '<div class="muted">解析：' + esc(q.analysis) + '</div>' : '') +
      '</div>').join('');
    $view.innerHTML =
      '<div class="card"><h2>答题结果</h2>' +
      '<p>得分 <strong>' + esc(d.score) + '</strong> · 星级 ' + '★'.repeat(d.stars || 0) +
      ' · ' + (d.passed ? '已通过' : '未通过') + ' · 答对 ' + (d.correctCount || 0) + '/' + (d.totalCount || 0) +
      ' · 用时 ' + (d.durationSec || 0) + ' 秒</p>' +
      '<div class="actions"><a class="btn secondary" href="#/levels">返回地图</a>' +
      '<a class="btn secondary" href="#/attempts">闯关记录</a></div></div>' +
      '<div class="card"><h2>逐题回顾</h2>' + qs + '</div>';
  } catch (err) { $view.innerHTML = '<div class="card empty">' + esc(err.message) + '</div>'; }
}

// ========== 视图：闯关记录 ==========
async function myAttemptsView() {
  $view.innerHTML = '<div class="empty">加载中…</div>';
  try {
    const list = await API.myAttempts();
    const rows = (list || []).map(a =>
      '<tr><td>' + a.attemptId + '</td><td>' + esc(a.levelTitle) + '</td><td>' + esc(a.score) +
      '</td><td>' + '★'.repeat(a.stars || 0) + '</td><td>' + (a.durationSec || 0) + '</td><td>' + fmtTime(a.submitTime) + '</td>' +
      '<td><button class="btn small secondary" data-id="' + a.attemptId + '">结果</button></td></tr>').join('');
    $view.innerHTML =
      '<div class="card"><h2>闯关记录</h2><div class="table-wrap"><table>' +
      '<thead><tr><th>尝试号</th><th>关卡</th><th>得分</th><th>星级</th><th>用时</th><th>提交时间</th><th>操作</th></tr></thead><tbody>' +
      (rows || '<tr><td colspan="7" class="empty">暂无记录</td></tr>') + '</tbody></table></div></div>';
    $view.querySelectorAll('button[data-id]').forEach(b => {
      b.onclick = () => location.hash = '#/result/' + b.dataset.id;
    });
  } catch (err) { $view.innerHTML = '<div class="card empty">' + esc(err.message) + '</div>'; }
}

// ========== 视图：学习报告（掌握度 + 错题本） ==========
async function reportsView() {
  $view.innerHTML = '<div class="empty">加载中…</div>';
  try {
    const d = await API.reportMe();
    const mastery = (d.mastery || []).map(m =>
      '<tr><td>' + esc(m.knowledge_id) + '</td><td>' + esc(m.mastery) + '%</td><td>' + (m.sample_count || 0) + '</td></tr>').join('');
    const wrong = (d.wrong || []).map(w =>
      '<tr><td>' + esc(w.stem) + '</td><td>' + esc(w.answer_content) + '</td><td>' + fmtTime(w.answered_at) + '</td></tr>').join('');
    $view.innerHTML =
      '<div class="card"><h2>知识点掌握度</h2><div class="table-wrap"><table>' +
      '<thead><tr><th>知识点ID</th><th>正确率</th><th>样本数</th></tr></thead><tbody>' +
      (mastery || '<tr><td colspan="3" class="empty">暂无数据</td></tr>') + '</tbody></table></div></div>' +
      '<div class="card"><h2>错题本</h2><div class="table-wrap"><table>' +
      '<thead><tr><th>题干</th><th>你的答案</th><th>作答时间</th></tr></thead><tbody>' +
      (wrong || '<tr><td colspan="3" class="empty">暂无错题</td></tr>') + '</tbody></table></div></div>';
  } catch (err) { $view.innerHTML = '<div class="card empty">' + esc(err.message) + '</div>'; }
}

// ========== 视图：排行榜 ==========
async function leaderboardView() {
  $view.innerHTML = '<div class="empty">加载中…</div>';
  try {
    const list = await API.leaderboardTotal();
    const rows = (list || []).map(r =>
      '<tr><td>' + r.rankNo + '</td><td>' + esc(r.nickname) + '</td><td>' + (r.totalPoints || 0) +
      '</td><td>' + esc(r.correctRate) + '%</td><td>' + (r.avgDuration || 0) + ' 秒</td></tr>').join('');
    $view.innerHTML =
      '<div class="card"><h2>总排行榜</h2><div class="table-wrap"><table>' +
      '<thead><tr><th>名次</th><th>昵称</th><th>积分</th><th>正确率</th><th>平均用时</th></tr></thead><tbody>' +
      (rows || '<tr><td colspan="5" class="empty">暂无排名</td></tr>') + '</tbody></table></div></div>';
  } catch (err) { $view.innerHTML = '<div class="card empty">' + esc(err.message) + '</div>'; }
}

// ---------- 启动 ----------
window.addEventListener('hashchange', route);
route();
