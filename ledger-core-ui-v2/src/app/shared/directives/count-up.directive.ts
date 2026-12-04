import { Directive, effect, ElementRef, inject, input, OnDestroy } from '@angular/core';

/**
 * Animates a number from its previous value to the new one. Falls back to the
 * final value immediately when the user prefers reduced motion.
 */
@Directive({ selector: '[appCountUp]', standalone: true })
export class CountUpDirective implements OnDestroy {
  readonly appCountUp = input.required<number | null | undefined>();
  readonly decimals = input(0);
  readonly durationMs = input(900);

  private readonly element = inject<ElementRef<HTMLElement>>(ElementRef).nativeElement;
  private current = 0;
  private frame = 0;

  constructor() {
    effect(() => {
      const target = Number(this.appCountUp() ?? 0);
      const decimals = this.decimals();
      const duration = this.durationMs();
      this.animate(target, decimals, duration);
    });
  }

  ngOnDestroy(): void {
    cancelAnimationFrame(this.frame);
  }

  private animate(target: number, decimals: number, duration: number): void {
    cancelAnimationFrame(this.frame);
    const reduced = typeof matchMedia === 'function' && matchMedia('(prefers-reduced-motion: reduce)').matches;
    if (reduced || duration <= 0 || !Number.isFinite(target)) {
      this.render(target, decimals);
      return;
    }

    const from = this.current;
    const start = performance.now();
    const step = (now: number) => {
      const progress = Math.min(1, (now - start) / duration);
      const eased = 1 - Math.pow(1 - progress, 4);
      this.render(from + (target - from) * eased, decimals);
      if (progress < 1) {
        this.frame = requestAnimationFrame(step);
      }
    };
    this.frame = requestAnimationFrame(step);
  }

  private render(value: number, decimals: number): void {
    this.current = value;
    this.element.textContent = value.toLocaleString('en-IN', {
      minimumFractionDigits: decimals,
      maximumFractionDigits: decimals,
    });
  }
}
