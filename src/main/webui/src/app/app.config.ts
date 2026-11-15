import { ApplicationConfig, provideZoneChangeDetection } from '@angular/core';

import {provideHttpClient, withInterceptors, withXhr} from "@angular/common/http";
import { provideAnimationsAsync } from '@angular/platform-browser/animations/async';
import {credentialsInterceptor} from "./auth/credentials.interceptor";

export const appConfig: ApplicationConfig = {
  providers: [
    provideZoneChangeDetection({ eventCoalescing: true }),
    provideHttpClient(withXhr(), withInterceptors([credentialsInterceptor])),
    provideAnimationsAsync()
  ]
};
