/* tslint:disable */
/* eslint-disable */
import { HttpClient, HttpContext, HttpResponse } from '@angular/common/http';
import { Observable } from 'rxjs';
import { filter, map } from 'rxjs/operators';
import { StrictHttpResponse } from '../../strict-http-response';
import { RequestBuilder } from '../../request-builder';

import { PageResponseBorrowedBooksResponse } from '../../models/page-response-borrowed-books-response';

export interface FindAllLentOutBooks$Params {
  page?: number;
  size?: number;
}

export function findAllLentOutBooks(http: HttpClient, rootUrl: string, params?: FindAllLentOutBooks$Params, context?: HttpContext): Observable<StrictHttpResponse<PageResponseBorrowedBooksResponse>> {
  const rb = new RequestBuilder(rootUrl, findAllLentOutBooks.PATH, 'get');
  if (params) {
    rb.query('page', params.page, {});
    rb.query('size', params.size, {});
  }

  return http.request(
    rb.build({ responseType: 'json', accept: 'application/json', context })
  ).pipe(
    filter((r: any): r is HttpResponse<any> => r instanceof HttpResponse),
    map((r: HttpResponse<any>) => {
      return r as StrictHttpResponse<PageResponseBorrowedBooksResponse>;
    })
  );
}

findAllLentOutBooks.PATH = '/books/lent-out';
