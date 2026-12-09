import {
  AfterViewInit,
  Directive,
  ElementRef,
  Input,
  NgZone,
  OnChanges,
  OnDestroy,
  SimpleChanges
} from '@angular/core';

/**
 * Sets the native title tooltip only when the host text is visually truncated.
 */
@Directive({
  selector: '[etOverflowTitle]',
  standalone: true
})
export class OverflowTitleDirective implements AfterViewInit, OnChanges, OnDestroy {
  @Input('etOverflowTitle') fullText: string | null | undefined = '';

  private readonly ro?: ResizeObserver;
  private frame = 0;

  constructor(
    private readonly host: ElementRef<HTMLElement>,
    private readonly zone: NgZone
  ) {
    if (typeof ResizeObserver !== 'undefined') {
      this.ro = new ResizeObserver(() => this.queueUpdate());
    }
  }

  ngAfterViewInit(): void {
    this.ro?.observe(this.host.nativeElement);
    this.queueUpdate();
  }

  ngOnChanges(changes: SimpleChanges): void {
    if (changes['fullText']) {
      this.queueUpdate();
    }
  }

  ngOnDestroy(): void {
    this.ro?.disconnect();
    if (this.frame) {
      cancelAnimationFrame(this.frame);
    }
  }

  private queueUpdate(): void {
    if (this.frame) {
      cancelAnimationFrame(this.frame);
    }
    this.zone.runOutsideAngular(() => {
      this.frame = requestAnimationFrame(() => {
        this.frame = 0;
        this.applyTitle();
      });
    });
  }

  private applyTitle(): void {
    const el = this.host.nativeElement;
    const text = (this.fullText ?? el.textContent ?? '').trim();
    const truncated = text.length > 0 && el.scrollWidth > el.clientWidth + 1;
    if (truncated) {
      el.setAttribute('title', text);
    } else {
      el.removeAttribute('title');
    }
  }
}
