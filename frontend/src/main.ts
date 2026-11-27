import { createApp } from "vue";
import { createRouter, createWebHistory } from "vue-router";
import "bootstrap/dist/css/bootstrap.min.css";
import "./styles.css";
import App from "./App.vue";
import { refreshUser, session } from "./lib/api";
import Dashboard from "./views/Dashboard.vue";
import Catalog from "./views/Catalog.vue";
import Auth from "./views/Auth.vue";
import CourseDetail from "./views/CourseDetail.vue";
import Learning from "./views/Learning.vue";
import Manage from "./views/Manage.vue";
import Admin from "./views/Admin.vue";
import Account from "./views/Account.vue";
const router = createRouter({
  history: createWebHistory(),
  routes: [
    { path: "/", redirect: () => (session.user ? "/dashboard" : "/catalog") },
    { path: "/dashboard", component: Dashboard, meta: { auth: true } },
    { path: "/catalog", component: Catalog },
    { path: "/courses/:id", component: CourseDetail },
    ...["login", "register", "forgot", "reset", "verify-email"].map((p) => ({
      path: "/" + p,
      component: Auth,
    })),
    { path: "/learn/:id", component: Learning, meta: { auth: true } },
    {
      path: "/manage/:id",
      component: Manage,
      meta: { roles: ["ADMIN", "INSTRUCTOR"] },
    },
    { path: "/admin", component: Admin, meta: { roles: ["ADMIN"] } },
    ...[
      "my-courses",
      "certificates",
      "notifications",
      "profile",
      "verify",
      "transactions",
      "about",
    ].map((p) => ({
      path: "/" + p,
      component: Account,
      meta: { auth: !["verify", "about"].includes(p) },
    })),
    { path: "/:pathMatch(.*)*", component: Account },
  ],
});
router.beforeEach(async (to) => {
  if (!session.ready) await refreshUser();
  if ((to.meta.auth || to.meta.roles) && !session.user)
    return { path: "/login", query: { next: to.fullPath } };
  if (
    to.meta.roles &&
    !(to.meta.roles as string[]).includes(session.user?.role)
  )
    return "/dashboard";
});
createApp(App).use(router).mount("#app");
