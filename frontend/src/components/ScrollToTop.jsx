import { useLayoutEffect, useRef } from "react";
import { useLocation, useNavigationType } from "react-router-dom";

const scrollKeys = new Set([" ", "ArrowUp", "ArrowDown", "PageUp", "PageDown", "Home", "End"]);

export default function ScrollToTop() {
  const { key, pathname } = useLocation();
  const navigationType = useNavigationType();
  const positions = useRef(new Map());
  const previousPath = useRef(null);

  useLayoutEffect(() => {
    const previousMode = window.history.scrollRestoration;
    window.history.scrollRestoration = "manual";
    return () => { window.history.scrollRestoration = previousMode; };
  }, []);

  useLayoutEffect(() => {
    const target = navigationType === "POP" ? positions.current.get(key) : undefined;
    const root = document.scrollingElement;
    const main = document.querySelector(".community-main");
    let restoring = target > 0;
    const resizeObserver = new ResizeObserver(restore);
    const loadingObserver = new MutationObserver(restore);

    function savePosition() {
      if (!restoring) positions.current.set(key, window.scrollY);
    }

    function finishRestoring() {
      restoring = false;
      resizeObserver.disconnect();
      loadingObserver.disconnect();
      savePosition();
    }

    function restore() {
      if (!restoring || main?.querySelector("[data-scroll-loading]")) return;
      window.scrollTo({ top: target, left: 0, behavior: "instant" });
      if (root.scrollHeight - root.clientHeight >= target) finishRestoring();
    }

    function cancelOnUserScroll() {
      if (restoring) finishRestoring();
    }

    function handleScrollKey(event) {
      if (scrollKeys.has(event.key)) cancelOnUserScroll();
    }

    if (pathname !== previousPath.current || navigationType === "POP") {
      window.scrollTo({ top: 0, left: 0, behavior: "instant" });
    }
    previousPath.current = pathname;
    restore();

    if (restoring) {
      resizeObserver.observe(document.body);
      if (main) loadingObserver.observe(main, {
        subtree: true, attributes: true, attributeFilter: ["data-scroll-loading"],
      });
    }

    savePosition();
    window.addEventListener("scroll", savePosition, { passive: true });
    window.addEventListener("wheel", cancelOnUserScroll, { passive: true });
    window.addEventListener("touchmove", cancelOnUserScroll, { passive: true });
    window.addEventListener("keydown", handleScrollKey);
    return () => {
      resizeObserver.disconnect();
      loadingObserver.disconnect();
      window.removeEventListener("scroll", savePosition);
      window.removeEventListener("wheel", cancelOnUserScroll);
      window.removeEventListener("touchmove", cancelOnUserScroll);
      window.removeEventListener("keydown", handleScrollKey);
    };
  }, [key, pathname, navigationType]);

  return null;
}
