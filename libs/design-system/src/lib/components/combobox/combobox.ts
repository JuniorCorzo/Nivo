import {
  Combobox as AriaCombobox,
  ComboboxPopup,
  ComboboxWidget,
} from "@angular/aria/combobox";
import {
  Listbox as AriaListbox,
  Option as AriaOption,
} from "@angular/aria/listbox";
import { OverlayModule } from "@angular/cdk/overlay";
import {
  afterRenderEffect,
  ChangeDetectionStrategy,
  Component,
  computed,
  effect,
  forwardRef,
  input,
  output,
  signal,
  viewChild,
  viewChildren,
} from "@angular/core";
import type { OnDestroy } from "@angular/core";
import { NG_VALUE_ACCESSOR } from "@angular/forms";
import type { ControlValueAccessor } from "@angular/forms";
import type { ValidationError } from "@angular/forms/signals";

/**
 * Searchable autocomplete combobox built on `@angular/aria/combobox` and CDK Overlay.
 * Implements {@link ControlValueAccessor} for reactive and template-driven forms.
 */
@Component({
  changeDetection: ChangeDetectionStrategy.OnPush,
  imports: [
    AriaCombobox,
    ComboboxPopup,
    ComboboxWidget,
    AriaListbox,
    AriaOption,
    OverlayModule,
  ],
  providers: [
    {
      multi: true,
      provide: NG_VALUE_ACCESSOR,
      useExisting: forwardRef(() => ComboboxComponent),
    },
  ],
  selector: "nv-combobox",
  standalone: true,
  styles: `
    input::placeholder {
      color: var(--muted-foreground);
      opacity: 1;
    }
  `,
  template: `
    <div class="flex flex-col gap-1.5">
      @if (label()) {
        <label
          [for]="id()"
          class="font-sans text-sm font-medium text-(--foreground)"
        >
          {{ label() }}
          @if (required()) {
            <span class="ml-0.5 text-(--destructive)" aria-hidden="true"
              >*</span
            >
          }
        </label>
      }
      <div>
        <div #origin class="relative">
          <input
            [id]="id()"
            type="text"
            ngCombobox
            #ariaCombobox="ngCombobox"
            [placeholder]="placeholder()"
            [disabled]="isDisabled()"
            [attr.disabled]="isDisabled() ? '' : null"
            [value]="searchText()"
            (valueChange)="onSearchValueChange($event)"
            (blur)="onBlur()"
            (keydown)="onKeydown($event)"
            [class]="inputClasses()"
          />
        </div>

        <ng-template ngComboboxPopup [combobox]="ariaCombobox">
          @if (isOpen()) {
            <ng-template
              [cdkConnectedOverlay]="{
                origin,
                usePopover: 'inline',
                matchWidth: true,
              }"
              [cdkConnectedOverlayOpen]="true"
            >
              <div
                class="absolute z-50 mt-1 max-h-60 w-full overflow-auto rounded-md border border-(--input) bg-(--popover) text-(--popover-foreground) shadow-md"
              >
                @if (loading()) {
                  <div class="px-3 py-2 text-sm text-(--muted-foreground)">
                    Cargando...
                  </div>
                } @else if (hasErrors()) {
                  <ul
                    class="space-y-1 px-3 py-2 text-sm text-(--destructive)"
                    aria-live="polite"
                    role="alert"
                  >
                    @for (message of errorMessages(); track $index) {
                      <li>{{ message }}</li>
                    }
                  </ul>
                } @else if (filteredItems().length === 0) {
                  <div class="px-3 py-2 text-sm text-(--muted-foreground)">
                    Sin resultados
                  </div>
                } @else {
                  <div ngComboboxWidget ngListbox selectionMode="follow">
                    @for (item of filteredItems(); track $index) {
                      <div
                        ngOption
                        [value]="item"
                        [label]="displayFn()(item)"
                        class="hover:bg-accent hover:text-accent-foreground data-[active=true]:bg-accent data-[active=true]:text-accent-foreground aria-selected:bg-accent aria-selected:text-accent-foreground cursor-pointer px-3 py-2 font-sans text-sm transition-colors"
                        (mousedown)="onOptionMouseDown($event, item)"
                      >
                        {{ displayFn()(item) }}
                      </div>
                    }
                  </div>
                }
              </div>
            </ng-template>
          }
        </ng-template>
      </div>
      @if (hasErrors() && !isOpen()) {
        <ul
          class="mt-1 space-y-1 font-sans text-xs text-(--destructive)"
          aria-live="polite"
          role="alert"
        >
          @for (message of errorMessages(); track $index) {
            <li>
              {{ message }}
            </li>
          }
        </ul>
      }
    </div>
  `,
})
export class ComboboxComponent<T = unknown>
  implements ControlValueAccessor, OnDestroy
{
  // --- Public inputs ---
  /** Unique element ID linking the `<label>` and `<input>`. */
  readonly id = input<string>(
    `nv-combobox-${Math.random().toString(36).slice(2)}`
  );
  /** Optional field label rendered above the input. */
  readonly label = input<string>("");
  /** Displays a required indicator next to the label when `true`. */
  readonly required = input<boolean>(false);
  /** Placeholder text shown when the search input is empty. */
  readonly placeholder = input<string>("");
  /** Full collection of selectable items to filter and render in the dropdown. */
  readonly items = input<T[]>([]);
  /** Projects an item into its human-readable option and input display string. */
  readonly displayFn = input<(item: T) => string>(String);
  /** Optional custom predicate for filtering items against the debounced search query. */
  readonly filterFn = input<
    ((item: T, query: string) => boolean) | undefined
  >();
  /** Displays a loading indicator inside the popup while async options are fetched. */
  readonly loading = input<boolean>(false);
  /** Validation error string or Signal Forms error list rendered in the popup or below the field. */
  readonly error = input<
    string | ValidationError.WithFieldTree[] | undefined
  >();
  /** Disables typing and option selection when `true`. */
  readonly disabled = input<boolean>(false);
  /** Debounce delay in milliseconds before applying the search filter. */
  readonly debounceMs = input<number>(300);

  readonly errorMessages = computed(() => {
    const error = this.error();

    if (!error) {
      return [];
    }

    if (Array.isArray(error)) {
      return error.map((item) => item.message);
    }

    return [error];
  });

  readonly hasErrors = computed(() => this.errorMessages().length > 0);

  // --- Output ---
  /** Emits the chosen item when the user confirms a selection via pointer or keyboard. */
  readonly selectionChange = output<T>();

  // --- Internal state ---
  readonly searchText = signal("");
  private readonly formDisabled = signal(false);
  private debounceTimer: ReturnType<typeof setTimeout> | undefined;
  private readonly debouncedSearchText = signal("");
  private readonly combobox = viewChild<AriaCombobox>(AriaCombobox);
  private readonly listbox = viewChild<AriaListbox<T>>(AriaListbox);
  private readonly options = viewChildren<AriaOption<T>>(AriaOption);

  private onModelChange?: (value: string) => void;
  private onModelTouched?: () => void;

  // --- Computed ---
  readonly isDisabled = computed(() => this.disabled() || this.formDisabled());

  readonly isOpen = computed(() => this.combobox()?.expanded() ?? false);

  readonly filteredItems = computed<T[]>(() => {
    const query = this.debouncedSearchText();
    const items = this.items();
    if (!query) {
      return items;
    }
    const customFilter = this.filterFn();
    if (customFilter) {
      return items.filter((item) => customFilter(item, query));
    }
    return items.filter((item) => {
      const display = this.displayFn()(item).toLowerCase();
      return display.includes(query.toLowerCase());
    });
  });

  readonly inputClasses = computed(() => {
    const base =
      "flex h-10 w-full rounded-md border bg-transparent px-3 py-2 text-sm font-sans transition-colors focus-visible:outline-none focus-visible:ring-1 focus-visible:ring-[var(--ring)] disabled:cursor-not-allowed disabled:opacity-50";
    const border =
      !this.hasErrors() || this.isOpen()
        ? "border-[var(--input)]"
        : "border-[var(--destructive)]";
    return `${base} ${border} text-[var(--foreground)]`;
  });

  constructor() {
    effect(() => {
      if (this.isDisabled()) {
        this.combobox()?.expanded.set(false);
      }
    });

    afterRenderEffect(() => {
      const activeOption = this.options().find((option) => option.active());
      setTimeout(
        () => activeOption?.element.scrollIntoView({ block: "nearest" }),
        50
      );
    });

    afterRenderEffect(() => {
      if (!this.isOpen()) {
        setTimeout(() => this.listbox()?.element.scrollTo(0, 0), 150);
      }
    });
  }

  // --- Public methods ---
  onSearchValueChange(value: string): void {
    if (this.isDisabled()) {
      return;
    }

    this.searchText.set(value);
    this.onModelChange?.(value);

    if (this.debounceTimer) {
      clearTimeout(this.debounceTimer);
    }
    const ms = this.debounceMs();

    if (ms <= 0) {
      this.debouncedSearchText.set(value);
    } else {
      this.debounceTimer = setTimeout(() => {
        this.debouncedSearchText.set(value);
      }, ms);
    }
  }

  onBlur(): void {
    this.onModelTouched?.();
  }

  onKeydown(event: KeyboardEvent): void {
    if (this.isDisabled() || event.key !== "Enter") {
      return;
    }

    const item = this.getActiveOrSelectedItem();
    if (item === undefined) {
      return;
    }

    event.preventDefault();
    this.selectItem(item);
  }

  onOptionMouseDown(event: MouseEvent, item: T): void {
    if (this.isDisabled()) {
      return;
    }

    event.preventDefault();
    this.selectItem(item);
  }

  selectItem(item: T): void {
    if (this.isDisabled()) {
      return;
    }

    const displayText = this.displayFn()(item);
    this.searchText.set(displayText);
    this.debouncedSearchText.set(displayText);
    this.onModelChange?.(displayText);
    this.selectionChange.emit(item);
    this.combobox()?.expanded.set(false);
  }

  private getActiveOrSelectedItem(): T | undefined {
    const index = this.options().findIndex(
      (option) => option.active() || option.selected()
    );

    return index === -1 ? undefined : this.filteredItems()[index];
  }

  // --- CVA ---
  writeValue(value: string): void {
    this.searchText.set(value ?? "");
    this.debouncedSearchText.set(value ?? "");
  }

  registerOnChange(fn: (value: string) => void): void {
    this.onModelChange = fn;
  }

  registerOnTouched(fn: () => void): void {
    this.onModelTouched = fn;
  }

  setDisabledState(isDisabled: boolean): void {
    this.formDisabled.set(isDisabled);
  }

  ngOnDestroy(): void {
    if (this.debounceTimer) {
      clearTimeout(this.debounceTimer);
    }
  }
}
