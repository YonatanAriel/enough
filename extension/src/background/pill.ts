/**
 * Runs inside the page, so it can use nothing from outside this function.
 * Styles are set one by one because a page may forbid style sheets.
 */
export function showPill(text: string, direction: "rtl" | "ltr"): void {
  const pill = document.createElement("div");
  pill.setAttribute("role", "status");
  pill.dir = direction;
  Object.assign(pill.style, {
    all: "initial",
    position: "fixed",
    inset: "16px auto auto 50%",
    transform: "translateX(-50%)",
    padding: "12px 20px",
    borderRadius: "999px",
    background: "#0E3A40",
    color: "#E9EFF0",
    font: "600 15px/1.4 system-ui, sans-serif",
    boxShadow: "0 0 0 2px #EDA420",
    pointerEvents: "none",
    zIndex: "2147483647",
  });
  pill.textContent = text;
  document.documentElement.append(pill);
  // A popover is drawn above a full-screen video, where a plain element would be hidden.
  if (document.fullscreenElement && "popover" in pill) {
    pill.popover = "manual";
    pill.showPopover();
  }
  setTimeout(() => pill.remove(), 4000);
}
