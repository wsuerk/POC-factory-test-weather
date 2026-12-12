import { TestBed } from '@angular/core/testing';
import { of } from 'rxjs';
import { GreetingPage } from './greeting-page';
import { GreetingService } from './greeting.service';

describe('GreetingPage', () => {
  const greet = jest.fn();

  beforeEach(async () => {
    greet.mockReset();
    await TestBed.configureTestingModule({
      imports: [GreetingPage],
      providers: [{ provide: GreetingService, useValue: { greet } }],
    }).compileComponents();
  });

  it('shows the greeting for the name typed in', async () => {
    greet.mockReturnValue(of({ message: 'Hello, Ada!' }));
    const fixture = TestBed.createComponent(GreetingPage);
    const page = fixture.nativeElement as HTMLElement;
    await fixture.whenStable();

    page.querySelector('input')!.value = 'Ada';
    page.querySelector('button')!.click();
    await fixture.whenStable();

    expect(greet).toHaveBeenCalledWith('Ada');
    expect(page.querySelector('[data-testid="greeting"]')?.textContent?.trim()).toBe('Hello, Ada!');
  });

  it('shows no greeting before one is asked for', async () => {
    const fixture = TestBed.createComponent(GreetingPage);
    await fixture.whenStable();

    expect((fixture.nativeElement as HTMLElement).querySelector('[data-testid="greeting"]')).toBeNull();
  });
});
