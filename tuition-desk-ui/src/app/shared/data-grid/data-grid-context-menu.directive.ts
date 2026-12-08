import { Directive, TemplateRef } from '@angular/core';

@Directive({
  selector: 'ng-template[etGridContextMenu]',
  standalone: true
})
export class DataGridContextMenuDirective {
  constructor(public readonly template: TemplateRef<unknown>) {}
}
