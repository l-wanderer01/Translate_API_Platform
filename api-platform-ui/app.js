const { createApp, ref, computed, onMounted } = Vue;

createApp({
  setup() {
    const apiBaseUrl = computed(() => `${window.location.protocol}//${window.location.hostname}:8080`);

    const currentView = ref("home");
    const loading = ref(false);
    const notice = ref({
      type: "info",
      text: "우측 상단에서 로그인하거나 회원가입 후 API를 구매할 수 있습니다."
    });

    const apiList = ref([]);
    const purchaseList = ref([]);
    const paymentList = ref([]);

    const users = ref([]);
    const activeUserId = ref("");
    const loginUserId = ref("");

    const showLoginModal = ref(false);
    const showSignupModal = ref(false);

    const signupForm = ref({
      email: "",
      password: "",
      name: "",
      role: "CUSTOMER"
    });

    const catalogQuery = ref("");
    const catalogCategory = ref("ALL");

    const roleOptions = ["CUSTOMER", "PROVIDER"];

    const statusClass = computed(() => {
      if (notice.value.type === "success") return "notice-success";
      if (notice.value.type === "warn") return "notice-warn";
      if (notice.value.type === "error") return "notice-error";
      return "notice-info";
    });

    const activeUser = computed(() =>
      users.value.find((item) => String(item.id) === String(activeUserId.value)) || null
    );

    const activeUserLabel = computed(() => {
      if (!activeUser.value) return "비로그인 상태";
      return `${activeUser.value.name} (${activeUser.value.role}) · ID ${activeUser.value.id}`;
    });

    const catalogCategories = computed(() => {
      const values = [...new Set(apiList.value.map((item) => item.category).filter(Boolean))];
      return ["ALL", ...values];
    });

    const filteredApis = computed(() =>
      apiList.value.filter((item) => {
        const categoryMatched = catalogCategory.value === "ALL" || item.category === catalogCategory.value;
        const query = catalogQuery.value.trim().toLowerCase();
        const textMatched = !query
          || (item.title || "").toLowerCase().includes(query)
          || (item.description || "").toLowerCase().includes(query);
        return categoryMatched && textMatched;
      })
    );

    const paymentTotal = computed(() =>
      paymentList.value.reduce((sum, item) => sum + Number(item.amount || 0), 0)
    );

    const request = async (path, { method = "GET", body = null, userId = null } = {}) => {
      const headers = {
        Accept: "application/json",
        "Content-Type": "application/json"
      };

      if (userId) {
        headers["X-User-Id"] = String(userId);
      }

      const init = { method, headers };
      if (body && method !== "GET" && method !== "HEAD") {
        init.body = JSON.stringify(body);
      }

      const response = await fetch(`${apiBaseUrl.value}${path}`, init);
      const data = await response.json().catch(() => ({}));
      return { response, data };
    };

    const unwrap = (payload) => {
      if (!payload) return null;
      if (Object.prototype.hasOwnProperty.call(payload, "success")) return payload.data;
      return payload;
    };

    const throwApiError = (response, payload) => {
      const message = payload?.message || payload?.error || `HTTP ${response.status}`;
      throw new Error(message);
    };

    const setNotice = (type, text) => {
      notice.value = { type, text };
    };

    const formatPrice = (value) => {
      const amount = Number(value || 0);
      return `${amount.toLocaleString("ko-KR")} KRW`;
    };

    const formatDate = (value) => {
      if (!value) return "-";
      const date = new Date(value);
      if (Number.isNaN(date.getTime())) return value;
      return date.toLocaleString("ko-KR");
    };

    const switchView = async (view) => {
      currentView.value = view;
      if (view === "marketplace") {
        await loadApis();
      }
    };

    const loadApis = async () => {
      loading.value = true;
      try {
        const { response, data } = await request("/api/apis");
        if (!response.ok || !data?.success) {
          throwApiError(response, data);
        }
        apiList.value = unwrap(data) || [];
      } catch (error) {
        setNotice("error", `API 목록 조회 실패: ${error.message}`);
      } finally {
        loading.value = false;
      }
    };

    const loadPurchases = async () => {
      if (!activeUserId.value) {
        purchaseList.value = [];
        return;
      }

      try {
        const { response, data } = await request(`/api/purchases/user/${activeUserId.value}`, {
          userId: activeUserId.value
        });
        if (!response.ok || !data?.success) {
          throwApiError(response, data);
        }
        purchaseList.value = unwrap(data) || [];
      } catch (error) {
        setNotice("error", `구매 이력 조회 실패: ${error.message}`);
      }
    };

    const loadPayments = async () => {
      if (!activeUserId.value) {
        paymentList.value = [];
        return;
      }

      try {
        const { response, data } = await request(`/api/payments/user/${activeUserId.value}`, {
          userId: activeUserId.value
        });
        if (!response.ok || !data?.success) {
          throwApiError(response, data);
        }
        paymentList.value = unwrap(data) || [];
      } catch (error) {
        setNotice("error", `결제 이력 조회 실패: ${error.message}`);
      }
    };

    const applySelectedUser = async () => {
      if (!activeUserId.value) {
        setNotice("warn", "사용자를 먼저 선택해 주세요.");
        return;
      }
      setNotice("success", `활성 사용자 적용: ${activeUserLabel.value}`);
      await Promise.all([loadPurchases(), loadPayments()]);
    };

    const loginByUserId = async () => {
      if (!loginUserId.value) {
        setNotice("warn", "로그인할 사용자 ID를 입력해 주세요.");
        return;
      }

      loading.value = true;
      try {
        const { response, data } = await request(`/api/users/${loginUserId.value}`);
        if (!response.ok || !data?.success) {
          throwApiError(response, data);
        }

        const user = unwrap(data);
        users.value = [user, ...users.value.filter((item) => item.id !== user.id)];
        activeUserId.value = String(user.id);
        showLoginModal.value = false;
        loginUserId.value = "";

        setNotice("success", `로그인 완료: ${user.name}님`);
        await Promise.all([loadPurchases(), loadPayments()]);
      } catch (error) {
        setNotice("error", `로그인 실패: ${error.message}`);
      } finally {
        loading.value = false;
      }
    };

    const registerUser = async () => {
      if (!signupForm.value.email || !signupForm.value.password || !signupForm.value.name) {
        setNotice("warn", "회원가입 필수 항목을 모두 입력해 주세요.");
        return;
      }

      loading.value = true;
      try {
        const { response, data } = await request("/api/users/register", {
          method: "POST",
          body: signupForm.value
        });
        if (!response.ok || !data?.success) {
          throwApiError(response, data);
        }

        const user = unwrap(data);
        users.value = [user, ...users.value.filter((item) => item.id !== user.id)];
        activeUserId.value = String(user.id);
        showSignupModal.value = false;
        signupForm.value = { ...signupForm.value, email: "", password: "", name: "" };

        setNotice("success", `회원가입 완료: ${user.name}님`);
        await Promise.all([loadPurchases(), loadPayments()]);
      } catch (error) {
        setNotice("error", `회원가입 실패: ${error.message}`);
      } finally {
        loading.value = false;
      }
    };

    const purchaseApi = async (apiId) => {
      if (!activeUserId.value) {
        setNotice("warn", "로그인 후 구매할 수 있습니다.");
        return;
      }

      loading.value = true;
      try {
        const { response, data } = await request("/api/purchases", {
          method: "POST",
          body: { apiId },
          userId: activeUserId.value
        });
        if (!response.ok || !data?.success) {
          throwApiError(response, data);
        }

        setNotice("success", `API ${apiId} 구매 요청이 접수되었습니다.`);
        await Promise.all([loadPurchases(), loadPayments(), loadApis()]);
      } catch (error) {
        setNotice("error", `구매 실패: ${error.message}`);
      } finally {
        loading.value = false;
      }
    };

    onMounted(async () => {
      await loadApis();
    });

    return {
      apiBaseUrl,
      currentView,
      loading,
      notice,
      statusClass,
      apiList,
      purchaseList,
      paymentList,
      users,
      activeUserId,
      loginUserId,
      activeUserLabel,
      showLoginModal,
      showSignupModal,
      signupForm,
      roleOptions,
      catalogQuery,
      catalogCategory,
      catalogCategories,
      filteredApis,
      paymentTotal,
      formatPrice,
      formatDate,
      switchView,
      loadApis,
      loadPurchases,
      loadPayments,
      applySelectedUser,
      loginByUserId,
      registerUser,
      purchaseApi
    };
  },
  template: `
    <div class="app-shell">
      <header class="top-nav">
        <div class="brand">
          <span class="brand-mark">A</span>
          <div>
            <strong>AI Translate Hub</strong>
            <p>Mock Commerce Platform</p>
          </div>
        </div>

        <nav class="nav-links">
          <button class="nav-btn" :class="{ active: currentView === 'home' }" @click="switchView('home')">
            서비스 소개
          </button>
          <button class="nav-btn" :class="{ active: currentView === 'marketplace' }" @click="switchView('marketplace')">
            API 마켓플레이스
          </button>
        </nav>

        <div class="auth-actions">
          <button class="ghost" @click="showLoginModal = true">로그인</button>
          <button class="primary" @click="showSignupModal = true">회원가입</button>
        </div>
      </header>

      <section class="notice" :class="statusClass">
        <strong>알림</strong>
        <p>{{ notice.text }}</p>
        <p class="notice-meta">활성 사용자: {{ activeUserLabel }}</p>
      </section>

      <main v-if="currentView === 'home'" class="home-view">
        <section class="home-hero">
          <p class="eyebrow">Translation API Commerce</p>
          <h1>번역 API를 탐색하고, 구매하고, 바로 연동하는 플랫폼</h1>
          <p>
            STT, TTS, Dubbing API를 하나의 게이트웨이에서 제공하며 구매 후 즉시 서비스에 연결할 수 있습니다.
            공급자는 API를 등록하고 판매 성과를 추적할 수 있습니다.
          </p>
          <div class="hero-actions">
            <button class="primary" @click="switchView('marketplace')">API 마켓플레이스 보기</button>
            <button class="ghost" @click="showSignupModal = true">무료로 시작하기</button>
          </div>
        </section>

        <section class="feature-grid">
          <article class="feature-card">
            <h3>원스톱 API 카탈로그</h3>
            <p>카테고리와 검색 기반으로 필요한 번역 API를 빠르게 탐색합니다.</p>
          </article>
          <article class="feature-card">
            <h3>구매/결제 이력 관리</h3>
            <p>사용자 기준 구매 내역과 결제 데이터를 조회해 운영 상태를 파악합니다.</p>
          </article>
          <article class="feature-card">
            <h3>공급자 등록 확장</h3>
            <p>API 공급자는 서비스 등록 후 즉시 마켓에 노출하여 판매를 시작할 수 있습니다.</p>
          </article>
        </section>

        <section class="overview">
          <div class="overview-card">
            <h4>현재 등록 API</h4>
            <strong>{{ apiList.length }}</strong>
            <p>마켓에서 즉시 구매 가능한 API 수</p>
          </div>
          <div class="overview-card">
            <h4>내 결제 합계</h4>
            <strong>{{ formatPrice(paymentTotal) }}</strong>
            <p>로그인 사용자 결제 누적 금액</p>
          </div>
          <div class="overview-card">
            <h4>Gateway</h4>
            <strong>{{ apiBaseUrl }}</strong>
            <p>모든 API 요청의 진입점</p>
          </div>
        </section>
      </main>

      <main v-else class="market-view">
        <section class="market-head">
          <h1>API 마켓플레이스</h1>
          <p>구매 가능한 번역 API를 탐색하고 필요한 API를 즉시 구매하세요.</p>
          <div class="market-controls">
            <input v-model="catalogQuery" placeholder="API명 또는 설명 검색" />
            <select v-model="catalogCategory">
              <option v-for="item in catalogCategories" :key="item" :value="item">{{ item }}</option>
            </select>
            <button class="ghost" :disabled="loading" @click="loadApis">목록 새로고침</button>
          </div>
        </section>

        <section class="account-strip">
          <div class="account-left">
            <p class="account-title">구매 계정 선택</p>
            <p>{{ activeUserLabel }}</p>
          </div>
          <div class="account-right">
            <select v-model="activeUserId">
              <option value="">저장된 사용자 선택</option>
              <option v-for="user in users" :key="user.id" :value="String(user.id)">
                {{ user.name }} ({{ user.role }}) · ID {{ user.id }}
              </option>
            </select>
            <button class="ghost" :disabled="loading || !activeUserId" @click="applySelectedUser">적용</button>
            <button class="ghost" :disabled="loading || !activeUserId" @click="loadPurchases">내 구매</button>
            <button class="ghost" :disabled="loading || !activeUserId" @click="loadPayments">내 결제</button>
          </div>
        </section>

        <section class="market-layout">
          <div class="board-grid">
            <article class="market-card" v-for="api in filteredApis" :key="api.id">
              <div class="card-state">
                <span class="dot"></span>
                <span>판매중</span>
              </div>
              <h3>{{ api.title }}</h3>
              <div class="tag-row">
                <span class="tag">#{{ api.category }}</span>
                <span class="tag">#API</span>
              </div>
              <p class="card-desc">{{ api.description || '등록된 설명이 없습니다.' }}</p>
              <div class="card-metrics">
                <span>가격 {{ formatPrice(api.price) }}</span>
                <span>판매 {{ api.purchaseCount || 0 }}</span>
              </div>
              <button class="primary" :disabled="loading || !activeUserId" @click="purchaseApi(api.id)">구매하기</button>
            </article>
            <p v-if="filteredApis.length === 0" class="empty-board">조건에 맞는 API가 없습니다.</p>
          </div>

          <aside class="history-panel">
            <h3>내 구매 내역</h3>
            <ul>
              <li v-for="item in purchaseList" :key="item.id">
                <div>
                  <strong>#{{ item.id }}</strong>
                  <p>API {{ item.apiId }} · {{ formatDate(item.createdAt) }}</p>
                </div>
                <span class="tag">{{ item.status }}</span>
              </li>
              <li v-if="purchaseList.length === 0" class="empty-row">구매 내역이 없습니다.</li>
            </ul>

            <h3>내 결제 내역</h3>
            <ul>
              <li v-for="item in paymentList" :key="item.paymentId">
                <div>
                  <strong>#{{ item.paymentId }}</strong>
                  <p>{{ formatPrice(item.amount) }} · {{ formatDate(item.createdAt) }}</p>
                </div>
                <span class="tag">{{ item.status }}</span>
              </li>
              <li v-if="paymentList.length === 0" class="empty-row">결제 내역이 없습니다.</li>
            </ul>
          </aside>
        </section>
      </main>

      <div v-if="showLoginModal" class="modal-backdrop" @click.self="showLoginModal = false">
        <div class="modal">
          <h2>로그인</h2>
          <p>현재 목업 모드에서는 사용자 ID 기반 로그인으로 동작합니다.</p>
          <input v-model="loginUserId" placeholder="사용자 ID 입력" />
          <div class="modal-actions">
            <button class="primary" :disabled="loading" @click="loginByUserId">로그인</button>
            <button class="ghost" @click="showLoginModal = false">닫기</button>
          </div>
        </div>
      </div>

      <div v-if="showSignupModal" class="modal-backdrop" @click.self="showSignupModal = false">
        <div class="modal">
          <h2>회원가입</h2>
          <p>회원 정보를 입력하면 즉시 API 구매 계정으로 활성화됩니다.</p>
          <input v-model="signupForm.email" placeholder="이메일" />
          <input type="password" v-model="signupForm.password" placeholder="비밀번호" />
          <input v-model="signupForm.name" placeholder="이름" />
          <select v-model="signupForm.role">
            <option v-for="role in roleOptions" :key="role" :value="role">{{ role }}</option>
          </select>
          <div class="modal-actions">
            <button class="primary" :disabled="loading" @click="registerUser">회원가입</button>
            <button class="ghost" @click="showSignupModal = false">닫기</button>
          </div>
        </div>
      </div>
    </div>
  `
}).mount("#app");
