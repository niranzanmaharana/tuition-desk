import {
  AfterViewInit,
  Directive,
  ElementRef,
  EventEmitter,
  Input,
  OnChanges,
  OnDestroy,
  Output,
  SimpleChanges
} from '@angular/core';

@Directive({
  selector: '[appInfiniteScroll]',
  standalone: true
})
export class InfiniteScrollDirective implements AfterViewInit, OnChanges, OnDestroy {
  @Input() appInfiniteScrollDisabled = false;
  /** Scroll container used as IntersectionObserver root. Defaults to nearest grid scroller or viewport. */
  @Input() appInfiniteScrollRoot: Element | null = null;
  @Output() appInfiniteScroll = new EventEmitter<void>();

  private observer?: IntersectionObserver;
  private armed = true;

  constructor(private host: ElementRef<HTMLElement>) {}

  ngAfterViewInit(): void {
    this.setupObserver();
  }

  ngOnChanges(changes: SimpleChanges): void {
    if (changes['appInfiniteScrollRoot'] && !changes['appInfiniteScrollRoot'].firstChange) {
      this.setupObserver();
    }
    if (changes['appInfiniteScrollDisabled'] && !this.appInfiniteScrollDisabled) {
      this.armed = true;
    }
  }

  ngOnDestroy(): void {
    this.observer?.disconnect();
  }

  private setupObserver(): void {
    this.observer?.disconnect();
    const root =
      this.appInfiniteScrollRoot ||
      this.host.nativeElement.closest('.et-grid__scroller') ||
      null;

    this.observer = new IntersectionObserver(
      (entries) => {
        const visible = entries.some((entry) => entry.isIntersecting);
        if (!visible) {
          this.armed = true;
          return;
        }
        if (this.appInfiniteScrollDisabled || !this.armed) {
          return;
        }
        // If the list fits entirely in the scroller, the sentinel is always "visible".
        // Don't auto-fetch in that case — the footer Load more control covers it.
        if (root instanceof HTMLElement && root.scrollHeight <= root.clientHeight + 1) {
          return;
        }
        this.armed = false;
        this.appInfiniteScroll.emit();
      },
      {
        root,
        rootMargin: '80px 0px',
        threshold: 0
      }
    );
    this.observer.observe(this.host.nativeElement);
  }
}
