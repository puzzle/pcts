import { Directive, inject, input, TemplateRef } from '@angular/core';
import { TableConfig } from './table-config';

@Directive({
  selector: '[appExpandableRow]',
  standalone: true
})
export class RowDetailTemplateDirective<T, F = unknown> {
  appExpandableRow = input.required<TableConfig<T, F>>();

  template = inject(TemplateRef);

  static ngTemplateContextGuard<TContext, TFilter>(dir: RowDetailTemplateDirective<TContext, TFilter>,
    ctx: unknown): ctx is { $implicit: TContext } {
    return true;
  }
}
