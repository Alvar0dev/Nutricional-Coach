import { TestBed } from '@angular/core/testing';

import { PacienteDTO } from '../../core/models/paciente.dto';
import { PacienteFormComponent } from './paciente-form.component';

describe('PacienteFormComponent', () => {
  const crearPaciente = (): Omit<PacienteDTO, 'id' | 'fechaAlta'> => ({
    nombre: 'Carlos',
    apellidos: 'Ruiz',
    email: 'carlos@example.com',
    telefono: '600111222',
    objetivo: 'Definición'
  });

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [PacienteFormComponent]
    }).compileComponents();
  });

  it('renderiza etiquetas por defecto, etiquetas personalizadas y mensaje de error condicional', () => {
    const fixture = TestBed.createComponent(PacienteFormComponent);
    const component = fixture.componentInstance;
    component.paciente = crearPaciente();
    fixture.detectChanges();

    const submitBtn = fixture.nativeElement.querySelector('button[type="submit"]') as HTMLButtonElement;
    const cancelBtn = fixture.nativeElement.querySelector('button[type="button"]') as HTMLButtonElement;
    expect(submitBtn.textContent?.trim()).toBe('Guardar');
    expect(cancelBtn.textContent?.trim()).toBe('Cancelar');
    expect(fixture.nativeElement.querySelector('.error')).toBeNull();

    component.submitLabel = 'Actualizar';
    component.cancelLabel = 'Volver';
    component.error = 'Verifica nombre y email obligatorios.';
    fixture.detectChanges();

    expect(submitBtn.textContent?.trim()).toBe('Actualizar');
    expect(cancelBtn.textContent?.trim()).toBe('Volver');
    expect(fixture.nativeElement.querySelector('.error')?.textContent?.trim()).toBe(
      'Verifica nombre y email obligatorios.'
    );
  });

  it('sincroniza ngModel con los campos de entrada y deshabilita el envío cuando cargando es true', async () => {
    const fixture = TestBed.createComponent(PacienteFormComponent);
    const component = fixture.componentInstance;
    component.paciente = crearPaciente();
    fixture.detectChanges();
    await fixture.whenStable();

    const nombreInput = fixture.nativeElement.querySelector('#nombre') as HTMLInputElement;
    const emailInput = fixture.nativeElement.querySelector('#email') as HTMLInputElement;
    expect(nombreInput.value).toBe('Carlos');
    expect(emailInput.value).toBe('carlos@example.com');

    nombreInput.value = 'Carlos Alberto';
    nombreInput.dispatchEvent(new Event('input'));
    fixture.detectChanges();
    expect(component.paciente.nombre).toBe('Carlos Alberto');

    const submitBtn = fixture.nativeElement.querySelector('button[type="submit"]') as HTMLButtonElement;
    expect(submitBtn.disabled).toBeFalse();

    component.cargando = true;
    fixture.detectChanges();
    expect(submitBtn.disabled).toBeTrue();
  });

  it('emite submitted al enviar el formulario y cancelled al pulsar cancelar', () => {
    const fixture = TestBed.createComponent(PacienteFormComponent);
    const component = fixture.componentInstance;
    component.paciente = crearPaciente();
    const submitSpy = spyOn(component.submitted, 'emit');
    const cancelSpy = spyOn(component.cancelled, 'emit');
    fixture.detectChanges();

    const form = fixture.nativeElement.querySelector('form') as HTMLFormElement;
    form.dispatchEvent(new Event('ngSubmit'));

    const cancelBtn = fixture.nativeElement.querySelector('button[type="button"]') as HTMLButtonElement;
    cancelBtn.click();

    expect(submitSpy).toHaveBeenCalledTimes(1);
    expect(cancelSpy).toHaveBeenCalledTimes(1);
  });
});
