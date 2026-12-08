import { Directive, Input, TemplateRef } from '@angular/core';

@Directive({
  selector: 'ng-template[etGridCell]',
  standalone: true
})
export class DataGridCellDirective {
  @Input('etGridCell') columnKey = '';

  constructor(public readonly template: TemplateRef<unknown>) {}
}
