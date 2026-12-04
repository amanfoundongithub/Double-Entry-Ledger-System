import { Directive, effect, inject, input, TemplateRef, ViewContainerRef } from '@angular/core';
import { Permission } from '../../core/models/identity.models';
import { AuthService } from '../../core/services/auth.service';

/** Renders the host element only when the signed-in user holds every listed permission. */
@Directive({ selector: '[appCan]', standalone: true })
export class CanDirective {
  readonly appCan = input.required<Permission | Permission[]>();

  private readonly auth = inject(AuthService);
  private readonly template = inject(TemplateRef<unknown>);
  private readonly container = inject(ViewContainerRef);
  private visible = false;

  constructor() {
    effect(() => {
      const required = this.appCan();
      const allowed = this.auth.can(...(Array.isArray(required) ? required : [required]));
      if (allowed && !this.visible) {
        this.container.createEmbeddedView(this.template);
        this.visible = true;
      } else if (!allowed && this.visible) {
        this.container.clear();
        this.visible = false;
      }
    });
  }
}
