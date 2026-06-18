const header = document.querySelector("[data-site-header]");
const menuButton = document.querySelector("[data-menu-button]");
const siteNav = document.querySelector("[data-site-nav]");
const featureTabs = document.querySelectorAll("[data-feature]");
const featureContent = document.querySelector("[data-feature-content]");

const features = {
  dashboard: {
    kicker: "营养看板",
    title: "当天摄入、三大营养素和进度一屏可读。",
    body:
      "自动汇总饮食记录，帮助你快速判断今天是否偏离目标，也方便回看不同餐次对总摄入的影响。",
    percent: "72%",
    bars: ["76%", "58%", "42%"],
  },
  record: {
    kicker: "餐食记录",
    title: "支持拍照、选图和文字录入。",
    body:
      "一餐可以从图片开始，也可以直接用自然语言描述。AI 完成初步拆解后，你仍然可以手动确认和调整。",
    percent: "3",
    bars: ["88%", "64%", "70%"],
  },
  recommend: {
    kicker: "下一餐建议",
    title: "根据今天的饮食情况给出补充方向。",
    body:
      "结合已记录的摄入和用户资料，生成更贴近当天状态的下一餐建议，避免只看单餐热量。",
    percent: "AI",
    bars: ["68%", "82%", "54%"],
  },
  history: {
    kicker: "历史回看",
    title: "按日期查看记录，复盘趋势更直接。",
    body:
      "历史页保留每日餐食和营养数据，适合回看规律、发现缺口，也方便长期调整饮食策略。",
    percent: "30D",
    bars: ["62%", "74%", "57%"],
  },
  settings: {
    kicker: "模型设置",
    title: "Endpoint、API key 和模型名称由你配置。",
    body:
      "应用面向 OpenAI-compatible 服务，不绑定固定模型。你可以根据速度、价格和效果选择自己的服务。",
    percent: "Key",
    bars: ["80%", "50%", "66%"],
  },
};

function closeMenu() {
  menuButton?.setAttribute("aria-expanded", "false");
  siteNav?.classList.remove("is-open");
}

menuButton?.addEventListener("click", () => {
  const expanded = menuButton.getAttribute("aria-expanded") === "true";
  menuButton.setAttribute("aria-expanded", String(!expanded));
  siteNav?.classList.toggle("is-open", !expanded);
});

siteNav?.addEventListener("click", (event) => {
  if (event.target instanceof HTMLAnchorElement) {
    closeMenu();
  }
});

window.addEventListener("scroll", () => {
  header?.classList.toggle("is-scrolled", window.scrollY > 16);
});

featureTabs.forEach((tab) => {
  tab.addEventListener("click", () => {
    const key = tab.dataset.feature;
    const item = key ? features[key] : null;

    if (!item || !featureContent) return;

    featureTabs.forEach((button) => {
      const selected = button === tab;
      button.classList.toggle("is-active", selected);
      button.setAttribute("aria-selected", String(selected));
    });

    featureContent.innerHTML = `
      <div>
        <p class="feature-kicker">${item.kicker}</p>
        <h3>${item.title}</h3>
        <p>${item.body}</p>
      </div>
      <div class="metric-board" aria-hidden="true">
        <div class="ring">
          <span>${item.percent}</span>
        </div>
        <div class="bars">
          ${item.bars.map((bar) => `<span style="--bar: ${bar}"></span>`).join("")}
        </div>
      </div>
    `;
  });
});
