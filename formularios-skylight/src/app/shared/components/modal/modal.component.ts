import { Component, EventEmitter, Input, Output } from '@angular/core';

@Component({
  selector: 'app-modal',
  standalone: true,
  templateUrl: './modal.component.html',
  styleUrl: './modal.component.css'
})
export class ModalComponent {
  @Input() eyebrow = '';
  @Input() title = '';
  @Input() subtitle = '';
  @Input() size: 'md' | 'lg' = 'md';

  @Output() closed = new EventEmitter<void>();

  cerrar(): void {
    this.closed.emit();
  }
}
