/* The real buttons handle keyboard navigation and taps. Only drags are captured. */
(() => {
  if (!window.PointerEvent) return;
  const reduced = matchMedia("(prefers-reduced-motion: reduce)");
  const clamp = (n, min, max) => Math.min(max, Math.max(min, n));
  document.querySelectorAll("#bottom-nav, #send-mode-switch, #settings-sheet .segmented").forEach(attach);

  function createLens(bar, items) {
    const lens = document.createElement("div");
    const sample = document.createElement("div");
    lens.className = "tab-lens";
    lens.setAttribute("aria-hidden", "true");
    sample.className = "tab-sample";
    for (const item of items) {
      const label = document.createElement("span");
      label.className = "bottom-nav-item";
      for (const part of item.children) label.append(part.cloneNode(true));
      sample.append(label);
    }
    lens.append(sample);
    bar.append(lens);
    return lens;
  }

  function attach(bar) {
    const items = [...bar.querySelectorAll("button")];
    if (items.length < 2) return;
    const dock = bar.id === "bottom-nav";
    const lens = dock ? createLens(bar, items) : bar;
    bar.classList.add("has-lens");
    const selected = () => Math.max(0, items.findIndex(b => b.classList.contains("is-active")));
    let drag = null, request = 0, previous = 0;
    let x = selected(), target = x, speed = 0;
    let press = 0, pressSpeed = 0, drift = 0, recoil = 0, power = 0;

    // Keep momentum purely visual. The selected tab comes from the pointer, never the rebound.
    function brake(loss) {
      const energy = clamp((Math.abs(loss) - .9) / 8, 0, 1);
      if (energy < .04 || reduced.matches) return;
      power = energy;
      recoil = Math.sign(loss) * energy * 5.6;
    }
    function render(now) {
      request = 0;
      const elapsed = previous ? clamp((now - previous) / 1000, .001, .04) : .016;
      previous = now;
      if (drag && now - drag.lastMove > 36 && drag.v) {
        brake(drag.v);
        drag.v = 0;
      }
      const held = drag ? 1 : 0;
      const steps = Math.ceil(elapsed / .004);
      const dt = elapsed / steps;
      for (let i = 0; i < steps; i++) {
        if (drag?.moved) {
          x = target;
          speed = 0;
        } else {
          speed += ((target - x) * 590 - speed * 34) * dt;
          x += speed * dt;
        }
        pressSpeed += ((held - press) * 990 - 45 * pressSpeed) * dt;
        press += pressSpeed * dt;
        recoil -= (drift * 690 + recoil * (46 - 22 * power)) * dt;
        drift += recoil * dt;
      }
      const moving = !reduced.matches && (Math.abs(speed) + Math.abs(recoil) + Math.abs(pressSpeed) > .015 ||
        Math.abs(drift) + Math.abs(x - target) + Math.abs(held - press) > .001 || drag?.v);
      if (!moving) {
        previous = drift = speed = recoil = pressSpeed = 0;
        x = target;
        press = reduced.matches ? 0 : held;
      }
      const value = clamp(x + drift, -.024, items.length - .976);
      const stretch = reduced.matches ? 0 : clamp(Math.abs(drag?.v || speed) / 10 + Math.abs(drift) * 3, 0, 1);
      const edge = Math.min(value, items.length - 1 - value);
      lens.style.setProperty("--slot", value);
      if (dock) {
        lens.style.setProperty("--sx", Math.min(1.145 + Math.max(0, edge) * .3, 1 + .12 * press + .18 * stretch));
        lens.style.setProperty("--sy", 1 + .24 * press - .085 * stretch);
      } else {
        lens.style.setProperty("--sx", 1 + .02 * press + .06 * stretch);
        lens.style.setProperty("--sy", 1 + .08 * press - .08 * stretch);
      }
      if (moving) animate();
    }
    function animate() {
      if (!request) request = requestAnimationFrame(render);
    }
    const observer = new MutationObserver(() => {
      if (!drag) {
        const next = selected();
        if (next !== target) {
          target = next;
          if (!reduced.matches) pressSpeed = 48;
          animate();
        }
      }
    });
    items.forEach(item => observer.observe(item, { attributes: true, attributeFilter: ["class"] }));
    render(performance.now());

    bar.addEventListener("pointerdown", event => {
      if (event.button !== 0 || !event.isPrimary || drag) return;
      const first = items[0].getBoundingClientRect();
      const stride = items[1].getBoundingClientRect().left - first.left;
      if (!stride) return;
      drag = { id: event.pointerId, origin: event.clientX, x: event.clientX,
        left: first.left + (first.width - stride) / 2, width: stride, time: event.timeStamp, lastMove: performance.now(), v: 0 };
      drift = recoil = speed = 0;
      target = x;
      bar.classList.add("is-tracking");
      animate();
    });
    bar.addEventListener("pointermove", event => {
      if (!drag || drag.id !== event.pointerId) return;
      if (!drag.moved) {
        if (Math.abs(event.clientX - drag.origin) <= 5) return;
        drag.moved = true;
        bar.setPointerCapture(event.pointerId);
      }
      const dt = Math.max(1, event.timeStamp - drag.time);
      const sampleSpeed = clamp((event.clientX - drag.x) * 1000 / (drag.width * dt), -20, 20);
      if (sampleSpeed * drag.v < 0 && Math.abs(sampleSpeed) > .8) {
        drift = recoil = drag.v = 0;
      } else if (Math.abs(sampleSpeed) < Math.abs(drag.v) * .62) {
        brake(drag.v - sampleSpeed);
        drag.v = sampleSpeed;
      }
      drag.v += (sampleSpeed - drag.v) * (1 - Math.exp(-dt / 20));
      drag.x = event.clientX;
      drag.time = event.timeStamp;
      drag.lastMove = performance.now();
      target = clamp((drag.x - drag.left) / drag.width - .5, 0, items.length - 1);
      animate();
    });

    function finish(event) {
      if (event.type === "lostpointercapture" && event.target !== bar) return;
      if (!drag || (event.pointerId != null && drag.id !== event.pointerId)) return;
      const current = drag;
      drag = null;
      bar.classList.remove("is-tracking");
      if (event.type === "pointerup" && current.moved) {
        brake(current.v);
        items[Math.round(target)].click();
      }
      target = selected();
      animate();
    }
    window.addEventListener("pointerup", finish);
    window.addEventListener("pointercancel", finish);
    window.addEventListener("blur", finish);
    bar.addEventListener("lostpointercapture", finish);
  }
})();
