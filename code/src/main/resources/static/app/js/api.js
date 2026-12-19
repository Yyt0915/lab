/* api.js —— 与后端 Spring Boot 接口对接的封装
 * 部署在后端 static/app 目录下，与 8080 同域，无需跨域配置。
 * 统一响应信封：{ code, message, data, traceId }，成功 code 为 "0"。
 */
const API = {
  TOKEN_KEY: 'rsp_token',
  USER_KEY: 'rsp_user',

  token() { return localStorage.getItem(this.TOKEN_KEY) || ''; },
  user() { try { return JSON.parse(localStorage.getItem(this.USER_KEY) || 'null'); } catch (e) { return null; } },
  setSession(token, user) {
    localStorage.setItem(this.TOKEN_KEY, token);
    localStorage.setItem(this.USER_KEY, JSON.stringify(user || null));
  },
  clearSession() {
    localStorage.removeItem(this.TOKEN_KEY);
    localStorage.removeItem(this.USER_KEY);
  },

  async request(method, url, body, form) {
    const headers = {};
    const token = this.token();
    if (token) headers['Authorization'] = 'Bearer ' + token;

    let payload = null;
    if (form) {
      payload = body; // FormData，浏览器自动带 multipart 边界
    } else if (body !== undefined && body !== null) {
      headers['Content-Type'] = 'application/json;charset=UTF-8';
      payload = JSON.stringify(body);
    }

    const resp = await fetch(url, { method, headers, body: payload });

    // 未登录：清会话并回登录页
    if (resp.status === 401) {
      this.clearSession();
      location.hash = '#/login';
      throw new Error('未登录或令牌失效');
    }

    let json = null;
    const text = await resp.text();
    if (text) { try { json = JSON.parse(text); } catch (e) { json = null; } }

    if (!resp.ok || (json && String(json.code) !== '0')) {
      const msg = (json && json.message) || ('请求失败（HTTP ' + resp.status + '）');
      throw new Error(msg);
    }
    return json ? json.data : null;
  },

  // ---------- M1 认证 ----------
  register(data) { return this.request('POST', '/api/auth/register', data); },
  login(data) { return this.request('POST', '/api/auth/login', data); },
  logout(token) { return this.request('POST', '/api/auth/logout'); },
  me() { return this.request('GET', '/api/auth/me'); },
  profileUpdate(nickname) { return this.request('PUT', '/api/auth/profile', { nickname }); },

  // ---------- M2 公开故事 ----------
  stories(page, size) { return this.request('GET', '/api/stories?page=' + page + '&size=' + size); },
  storyDetail(id) { return this.request('GET', '/api/stories/' + id); },

  // ---------- M7 后台用户 ----------
  adminUsers(params) {
    const q = new URLSearchParams(params || {});
    return this.request('GET', '/api/admin/users?' + q.toString());
  },
  adminUserStatus(id, status) { return this.request('PUT', '/api/admin/users/' + id + '/status', { status }); },
  adminUserRoles(id, roleIds) { return this.request('PUT', '/api/admin/users/' + id + '/roles', { roleIds }); },
  adminUserResetPwd(id, newPassword) { return this.request('PUT', '/api/admin/users/' + id + '/reset-password', { newPassword }); },

  // ---------- M2 后台故事 / 章节 ----------
  adminStories(params) {
    const q = new URLSearchParams(params || {});
    return this.request('GET', '/api/admin/stories?' + q.toString());
  },
  adminStoryCreate(data) { return this.request('POST', '/api/admin/stories', data); },
  adminStoryUpdate(id, data) { return this.request('PUT', '/api/admin/stories/' + id, data); },
  adminStoryDelete(id) { return this.request('DELETE', '/api/admin/stories/' + id); },

  adminChapters(storyId) {
    const q = storyId ? '?storyId=' + storyId : '';
    return this.request('GET', '/api/admin/chapters' + q);
  },
  adminChapterCreate(data) { return this.request('POST', '/api/admin/chapters', data); },
  adminChapterUpdate(id, data) { return this.request('PUT', '/api/admin/chapters/' + id, data); },
  adminChapterDelete(id) { return this.request('DELETE', '/api/admin/chapters/' + id); },

  // ---------- M3 题库 ----------
  adminQuestions(params) {
    const q = new URLSearchParams(params || {});
    return this.request('GET', '/api/admin/questions?' + q.toString());
  },
  adminQuestionDetail(id) { return this.request('GET', '/api/admin/questions/' + id); },

  // ---------- M3 关卡 ----------
  adminLevels(chapterId) {
    const q = chapterId ? '?chapterId=' + chapterId : '';
    return this.request('GET', '/api/admin/levels' + q);
  },

  // ---------- M2 素材 ----------
  adminAssets(params) {
    const q = new URLSearchParams(params || {});
    return this.request('GET', '/api/admin/assets?' + q.toString());
  },
  adminAssetUpload(formData) { return this.request('POST', '/api/admin/assets', formData, true); },

  // ---------- M4 闯关 ----------
  levels() { return this.request('GET', '/api/levels'); },
  chapterLevels(chapterId) { return this.request('GET', '/api/chapters/' + chapterId + '/levels'); },
  startLevel(levelId) { return this.request('POST', '/api/levels/' + levelId + '/start', {}); },
  saveAnswers(attemptId, answers) { return this.request('PUT', '/api/attempts/' + attemptId + '/answers', { answers }); },
  submitAttempt(attemptId) { return this.request('POST', '/api/attempts/' + attemptId + '/submit'); },
  attemptResult(attemptId) { return this.request('GET', '/api/attempts/' + attemptId); },
  myAttempts() { return this.request('GET', '/api/attempts/my'); },

  // ---------- M5 报告 / 溯源 / 排行 ----------
  reportMe() { return this.request('GET', '/api/reports/me'); },
  questionTrace(qid) { return this.request('GET', '/api/trace/questions/' + qid); },
  leaderboardTotal() { return this.request('GET', '/api/leaderboards/total'); },
  leaderboardWeekly() { return this.request('GET', '/api/leaderboards/weekly'); }
};
